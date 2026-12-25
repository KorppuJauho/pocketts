#!/usr/bin/env bash
# Development commands. Everything runs in Docker (inside WSL on Windows), so no Java or Android SDK on the machine.
#
#   scripts/dev.sh image              build the build image (Java + Android SDK)
#   scripts/dev.sh test               unit tests
#   scripts/dev.sh apk                debug APK -> dist/
#   scripts/dev.sh apk-shrunk         the release's shrinking with the test key and log -> dist/
#   scripts/dev.sh screenshots        pictures of the screens (example data) -> docs/screenshots/
#   scripts/dev.sh ts-server up|down  start/stop the TeamSpeak test server container (TS_CONTAINER)
#   scripts/dev.sh it                 tests against that server (TS_TEST_SERVER)
#   scripts/dev.sh s3-server up|down  a second, throwaway TeamSpeak 6 server that keeps its files in S3 storage (RustFS),
#                                     with its own test keys and certificate; "down" removes all of it
#   scripts/dev.sh it-s3              the same tests against that one
#   scripts/dev.sh load [n] [s]       a busy channel on that server: n test clients (12) talk and chat for s seconds
#                                     (180), to see how the app holds up (its log's "Frames: late %" lines)
#   scripts/dev.sh devserver up|down  the page phones install test builds from and send their log to (DEV_PORT)
#   scripts/dev.sh viewer up|down     a "Stream viewer" on the test server that watches every stream, for testing
#                                     sharing without a second device; the dev page shows what it sees (/viewer).
#                                     It takes H.264 as the TeamSpeak app does; "viewer up webts" lets WebTS choose
#   scripts/dev.sh gradle <args>      any Gradle command
#   scripts/dev.sh keystore           make the release key (once; keep it safe, see DEVELOPING.md)
#   scripts/dev.sh release            the signed release APK -> dist/ (asks for the key's password)
#   scripts/dev.sh play-key PEPK PEM  the release key, encrypted for Google Play App Signing (asks for the password)
#
# This machine's own settings go in dev.env next to this repo's README (never committed), for example:
#   TS_CONTAINER=my-teamspeak-test      an existing TeamSpeak test server container
#   TS_TEST_SERVER=127.0.0.1:9987       where the tests connect to it
#   TS_TEST_FT_PORT=30033               its file transfer port, when published under another number
#   DEV_PORT=8686
#   POCKETTS_KEYSTORE=~/.pocketts/release.keystore   where the release key is (outside the repo; this is the default)
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
[ -f "$ROOT/dev.env" ] && . "$ROOT/dev.env"

IMAGE=pocketts-build
KEYSTORE="${POCKETTS_KEYSTORE:-$HOME/.pocketts/release.keystore}"
KEYSTORE="${KEYSTORE/#\~/$HOME}"
EXTRA=()  # more docker run options for one command
DEV_NAME=pocketts-dev
DEV_PORT="${DEV_PORT:-8686}"
VIEWER_NAME=pocketts-viewer
WEBTS_IMAGE="${WEBTS_IMAGE:-ghcr.io/korppujauho/webts:latest}"  # the stream viewer watches through WebTS
CPUS="${CPUS:-4}"   # keep builds from taking every core
# The S3 test server: a TeamSpeak 6 server and its storage on this machine's own network (ports 9987, 30033, 10080
# and 9000), the storage as s3.test with a certificate from a throwaway test authority. Keys and certificate are made
# by "s3-server up" in S3_DIR, readable only by you, and removed by "down".
S3_DIR="${S3_DIR:-$HOME/.pocketts-s3test}"
S3_TS=pocketts-s3-teamspeak
S3_STORE=pocketts-s3-storage
S3_IMAGE="${S3_IMAGE:-rustfs/rustfs:latest}"
S3_BUCKET=pocketts-test
S3_HOSTS=(--add-host "s3.test:127.0.0.1" --add-host "$S3_BUCKET.s3.test:127.0.0.1")

gradle() {
  # The build output goes to a Docker volume (fast), not next to the sources on the Windows drive.
  # Robolectric's Android jars (about 200 MB, which the app's tests run on) are kept in a volume too: downloaded again
  # on every run, Maven Central soon refuses them (HTTP 429, too many requests).
  # Host networking, so the tests reach a test server published on this machine.
  docker run --rm -t --network host --cpus "$CPUS" --memory 6g "${EXTRA[@]}" \
    -v "$ROOT":/work -v pocketts-gradle:/gradle -v pocketts-out:/out -v pocketts-m2:/root/.m2 \
    -e ANDROID_USER_HOME=/gradle/android-user \
    -e POCKETTS_BUILD_ROOT=/out -e TS_TEST_SERVER="${TS_TEST_SERVER_FOR_TESTS:-}" -e TS_TEST_FT_PORT="${TS_TEST_FT_PORT:-}" \
    -e TS_LOAD_CLIENTS="${TS_LOAD_CLIENTS:-}" -e TS_LOAD_SECONDS="${TS_LOAD_SECONDS:-}" \
    "$IMAGE" ./gradlew --no-daemon --console=plain "$@"
}

need() { [ -n "${!1:-}" ] || { echo "Set $1 in dev.env"; exit 1; }; }

# The test server's web query (path and parameters as $1), from the server's own network, where it listens. Its key
# is in the server container's settings; it goes in by environment and is never printed.
query() {
  local key
  key=$(docker inspect "$TS_CONTAINER" --format '{{range .Config.Env}}{{println .}}{{end}}' | sed -n 's/^TSSERVER_QUERY_ADMIN_API_KEY=//p')
  K="$key" docker run --rm --network "container:$TS_CONTAINER" -e K "$IMAGE" \
    bash -c 'curl -s -m 10 -H "x-api-key: $K" "http://127.0.0.1:10080/1/$1"' _ "$1"
}

case "${1:-}" in
  image)
    docker build -f "$ROOT/docker/build.Dockerfile" -t "$IMAGE" \
      --build-arg ACCEPT_ANDROID_SDK_LICENSE="${ACCEPT_ANDROID_SDK_LICENSE:-no}" "$ROOT/docker"
    ;;
  test)
    gradle :tsproto:test
    ;;
  screenshots)
    gradle :app:recordRoborazziDebug
    ;;
  apk)
    gradle :app:assembleDebug
    mkdir -p "$ROOT/dist"
    docker run --rm -v pocketts-out:/out -v "$ROOT/dist":/dist "$IMAGE" \
      bash -c 'cp /out/app/outputs/apk/debug/*.apk /dist/ && ls -l /dist'
    ;;
  apk-shrunk)
    # The release's shrinking, with the test key and the test log: for finding what shrinking broke
    gradle :app:assembleShrunk
    mkdir -p "$ROOT/dist"
    docker run --rm -v pocketts-out:/out -v "$ROOT/dist":/dist "$IMAGE" \
      bash -c 'cp /out/app/outputs/apk/shrunk/app-shrunk.apk /dist/PocketTS-shrunk-$(date +%Y%m%d-%H%M).apk && ls /dist | tail -1'
    ;;
  ts-server)
    need TS_CONTAINER
    case "${2:-}" in
      up) docker start "$TS_CONTAINER" >/dev/null && echo "$TS_CONTAINER started" ;;
      down) docker stop "$TS_CONTAINER" >/dev/null && echo "$TS_CONTAINER stopped" ;;
      *) echo "ts-server up|down"; exit 1 ;;
    esac
    ;;
  it)
    need TS_TEST_SERVER
    TS_TEST_SERVER_FOR_TESTS="$TS_TEST_SERVER" gradle :tsproto:test --tests '*ServerTest*' --rerun
    ;;
  s3-server)
    case "${2:-}" in
      up)
        if docker ps -a --format '{{.Names}}' | grep -qxE "$S3_TS|$S3_STORE"; then echo "Already up (s3-server down first)"; exit 1; fi
        if ss -lntu | grep -qE ':(9987|30033|10080|9000)\b'; then echo "Ports 9987, 30033, 10080 or 9000 are taken (another test server?)"; exit 1; fi
        TS6_IMAGE="${TS6_IMAGE:-$( [ -n "${TS_CONTAINER:-}" ] && docker inspect -f '{{.Config.Image}}' "$TS_CONTAINER" 2>/dev/null || echo teamspeaksystems/teamspeak6-server:latest)}"
        (
          umask 077
          mkdir -p "$S3_DIR/tls"
          cd "$S3_DIR"
          # Test keys only, made here and never printed
          ak=$(openssl rand -hex 12); sk=$(openssl rand -hex 24); qk=$(openssl rand -hex 20)
          printf 'RUSTFS_ACCESS_KEY=%s\nRUSTFS_SECRET_KEY=%s\nRUSTFS_ADDRESS=127.0.0.1:9000\nRUSTFS_CONSOLE_ENABLE=false\nRUSTFS_SERVER_DOMAINS=s3.test:9000\nRUSTFS_TLS_PATH=/tls\n' "$ak" "$sk" > storage.env
          printf 'TSSERVER_LICENSE_ACCEPTED=accept\nTSSERVER_S3FT_ENABLED=1\nTSSERVER_S3FT_ACCESS_KEY=%s\nTSSERVER_S3FT_SECRET_KEY=%s\nTSSERVER_S3FT_BUCKET=%s\nTSSERVER_S3FT_DOMAIN=s3.test:9000\nTSSERVER_S3FT_REGION=us-east-1\nTSSERVER_QUERY_HTTP_ENABLED=1\nTSSERVER_QUERY_HTTP_PORT=10080\nTSSERVER_QUERY_ADMIN_API_KEY=%s\n' "$ak" "$sk" "$S3_BUCKET" "$qk" > teamspeak.env
          printf 'AK=%s\nSK=%s\nQK=%s\n' "$ak" "$sk" "$qk" > keys.env
          # The storage's certificate, from a test authority that only these containers and the tests trust. Its own
          # key stays here; tls/ holds only what the containers read (as their own users, so it's readable)
          openssl req -x509 -newkey rsa:2048 -nodes -keyout ca.key -out tls/ca.pem -days 30 -subj "/CN=PocketTS S3 test" 2>/dev/null
          openssl req -newkey rsa:2048 -nodes -keyout tls/rustfs_key.pem -out s3.csr -subj "/CN=s3.test" 2>/dev/null
          printf 'subjectAltName=DNS:s3.test,DNS:*.s3.test\nbasicConstraints=CA:FALSE\nextendedKeyUsage=serverAuth\n' > ext.cnf
          openssl x509 -req -in s3.csr -CA tls/ca.pem -CAkey ca.key -CAcreateserial -out tls/rustfs_cert.pem -days 30 -extfile ext.cnf 2>/dev/null
          docker run --rm --entrypoint cat "$TS6_IMAGE" /etc/ssl/certs/ca-certificates.crt > tls/bundle.pem
          cat tls/ca.pem >> tls/bundle.pem
          chmod 755 tls && chmod 644 tls/*
        )
        docker run -d --name "$S3_STORE" --network host --cpus 1 --memory 1g --env-file "$S3_DIR/storage.env" \
          -v "$S3_DIR/tls":/tls:ro "$S3_IMAGE" >/dev/null
        (
          . "$S3_DIR/keys.env"
          for _ in $(seq 30); do
            curl -s -m 2 -o /dev/null --cacert "$S3_DIR/tls/ca.pem" --resolve s3.test:9000:127.0.0.1 https://s3.test:9000/ && break
            sleep 1
          done
          curl -sf -m 10 -o /dev/null --cacert "$S3_DIR/tls/ca.pem" --resolve s3.test:9000:127.0.0.1 \
            --aws-sigv4 "aws:amz:us-east-1:s3" --user "$AK:$SK" -X PUT "https://s3.test:9000/$S3_BUCKET"
        ) || { echo "The storage didn't start (docker logs $S3_STORE)"; exit 1; }
        docker run -d --name "$S3_TS" --network host "${S3_HOSTS[@]}" --cpus 2 --memory 1g \
          --env-file "$S3_DIR/teamspeak.env" -v pocketts-s3-teamspeak-data:/var/tsserver \
          -v "$S3_DIR/tls/bundle.pem":/etc/ssl/certs/ca-certificates.crt:ro "$TS6_IMAGE" >/dev/null
        (
          . "$S3_DIR/keys.env"
          q() { curl -s -m 10 -H "x-api-key: $QK" "http://127.0.0.1:10080/1/$1"; }
          for _ in $(seq 30); do q serverinfo | grep -c virtualserver_default_server_group > /dev/null && break; sleep 1; done
          # The test clients are guests: they may send, rename and delete files, as on a server that allows it
          group=$(q serverinfo | sed -n 's/.*"virtualserver_default_server_group":"\([0-9]*\)".*/\1/p')
          [ -n "$group" ] || exit 1
          for p in i_ft_file_upload_power i_ft_file_download_power i_ft_file_delete_power i_ft_file_rename_power \
                   i_ft_file_browse_power i_ft_directory_create_power; do
            q "servergroupaddperm?sgid=$group&permsid=$p&permvalue=100&permnegated=0&permskip=0" > /dev/null
          done
        ) || { echo "The TeamSpeak server didn't start (docker logs $S3_TS)"; exit 1; }
        docker logs "$S3_TS" 2>&1 | grep -c "S3 File Transfer Service enabled" > /dev/null || { echo "S3 isn't on (docker logs $S3_TS)"; exit 1; }
        echo "S3 test server up: TeamSpeak at 127.0.0.1:9987, its files in https://s3.test:9000 ($TS6_IMAGE)"
        ;;
      down)
        docker rm -fv "$S3_TS" "$S3_STORE" >/dev/null 2>&1 || true
        docker volume rm pocketts-s3-teamspeak-data >/dev/null 2>&1 || true
        rm -rf "$S3_DIR"
        echo "S3 test server removed (the storage's image stays: docker rmi $S3_IMAGE)"
        ;;
      *) echo "s3-server up|down"; exit 1 ;;
    esac
    ;;
  it-s3)
    [ -f "$S3_DIR/tls/ca.pem" ] || { echo "scripts/dev.sh s3-server up first"; exit 1; }
    EXTRA=("${S3_HOSTS[@]}" -v "$S3_DIR/tls/ca.pem":/s3/ca.pem:ro -e TS_TEST_S3_CA=/s3/ca.pem)
    TS_TEST_FT_PORT="" TS_TEST_SERVER_FOR_TESTS=127.0.0.1:9987 gradle :tsproto:test --tests '*ServerTest*' --rerun
    ;;
  load)
    need TS_TEST_SERVER
    need TS_CONTAINER
    # The server's flood protection blocks an address after about three quick connections: its limit is raised for
    # the run and put back afterwards (also if the run stops early)
    before=$(query serverinfo | sed -n 's/.*"virtualserver_antiflood_points_needed_ip_block":"\([0-9]*\)".*/\1/p')
    query "serveredit?virtualserver_antiflood_points_needed_ip_block=100000" > /dev/null
    trap 'query "serveredit?virtualserver_antiflood_points_needed_ip_block=${before:-250}" > /dev/null' EXIT
    TS_TEST_SERVER_FOR_TESTS="$TS_TEST_SERVER" TS_LOAD_CLIENTS="${2:-12}" TS_LOAD_SECONDS="${3:-180}" \
      gradle :tsproto:test --tests '*LoadTest*' --rerun
    ;;
  devserver)
    case "${2:-}" in
      up)
        mkdir -p "$ROOT/dist"
        docker rm -f "$DEV_NAME" >/dev/null 2>&1 || true
        docker run -d --name "$DEV_NAME" --cpus 1 -p "$DEV_PORT":8686 \
          -v "$ROOT/tools/devserver":/app:ro -v "$ROOT/dist":/dist \
          node:22-slim node /app/server.mjs >/dev/null
        echo "Test builds and phone logs: http://<this machine's address>:$DEV_PORT"
        ;;
      down) docker rm -f "$DEV_NAME" >/dev/null 2>&1 || true ;;
      *) echo "devserver up|down"; exit 1 ;;
    esac
    ;;
  viewer)
    # WebTS and a headless Chromium inside the test server's own network: they reach it as 127.0.0.1, and nothing
    # is opened to the outside. The viewer writes its log and pictures to dist/viewer.
    need TS_CONTAINER
    case "${2:-}" in
      up)
        docker build -q -t "$VIEWER_NAME" "$ROOT/tools/stream-viewer" >/dev/null
        docker rm -f "$VIEWER_NAME" "$VIEWER_NAME-webts" >/dev/null 2>&1 || true
        docker run -d --name "$VIEWER_NAME-webts" --cpus 1 --memory 512m --network "container:$TS_CONTAINER" \
          -e TS_HOST=127.0.0.1 -e TS_PORT=9987 -e PORT=3002 -e ACCESS_MODE=public -e I_UNDERSTAND_THIS_IS_PUBLIC=true \
          -e NICK_PREFIX= -e MAX_USERS=2 -e PICTURES=false -v "$VIEWER_NAME-webts:/app/data" "$WEBTS_IMAGE" >/dev/null
        mkdir -p "$ROOT/dist/viewer"
        rm -f "$ROOT/dist/viewer/viewer.log"
        # Video as H.264 like the TeamSpeak app takes it; "viewer up webts" lets WebTS choose (VP8 from PocketTS)
        docker run -d --name "$VIEWER_NAME" --cpus 2 --memory 2g --shm-size 512m --network "container:$TS_CONTAINER" \
          -e VIEWER_CODEC="${3:-h264}" -v "$ROOT/dist/viewer:/out" "$VIEWER_NAME" >/dev/null
        echo "Stream viewer started: the dev page shows what it sees (/viewer)"
        ;;
      down) docker rm -f "$VIEWER_NAME" "$VIEWER_NAME-webts" >/dev/null 2>&1 || true ;;
      *) echo "viewer up|down"; exit 1 ;;
    esac
    ;;
  gradle)
    shift
    gradle "$@"
    ;;
  keystore)
    # The release key: every update must be signed with it, so losing it means users can't update. Back it up.
    if [ -e "$KEYSTORE" ]; then echo "$KEYSTORE already exists: not made again."; exit 1; fi
    mkdir -p "$(dirname "$KEYSTORE")"
    chmod 700 "$(dirname "$KEYSTORE")"
    # As this user, so the key file is theirs (Docker would make it root's)
    docker run --rm -it --user "$(id -u):$(id -g)" -e HOME=/tmp -v "$(dirname "$KEYSTORE")":/keys "$IMAGE" \
      keytool -genkeypair -keystore "/keys/$(basename "$KEYSTORE")" -storetype PKCS12 -alias pocketts \
      -keyalg RSA -keysize 4096 -validity 10000 -dname "CN=PocketTS"
    chmod 600 "$KEYSTORE"
    echo "Made $KEYSTORE. Back it up somewhere safe (with its password): updates need it."
    ;;
  release)
    [ -f "$KEYSTORE" ] || { echo "No release key at $KEYSTORE: make one with scripts/dev.sh keystore"; exit 1; }
    read -r -s -p "Release key password: " KEYPASS; echo
    # The password goes to the build only, through the environment (not on the command line, not into files)
    export POCKETTS_KEYSTORE_PASSWORD="$KEYPASS"
    EXTRA=(-v "$(dirname "$KEYSTORE")":/keys:ro -e POCKETTS_KEYSTORE_FILE="/keys/$(basename "$KEYSTORE")" -e POCKETTS_KEYSTORE_PASSWORD)
    gradle :app:assembleRelease
    unset POCKETTS_KEYSTORE_PASSWORD KEYPASS
    VERSION=$(sed -n 's/.*versionName = "\(.*\)".*/\1/p' "$ROOT/app/build.gradle.kts" | head -1)
    mkdir -p "$ROOT/dist"
    docker run --rm -v pocketts-out:/out -v "$ROOT/dist":/dist "$IMAGE" bash -c \
      "cp /out/app/outputs/apk/release/app-release.apk /dist/PocketTS-$VERSION.apk && cd /dist && sha256sum PocketTS-$VERSION.apk"
    echo "dist/PocketTS-$VERSION.apk is ready to attach to the GitHub release."
    ;;
  play-key)
    # Google Play signs the app with our own release key, so the Play and GitHub versions are the same app.
    # Play Console gives pepk.jar and an encryption key (.pem); pepk encrypts the release key with it, so only Google
    # can open the result. The result goes next to the .pem, to upload in Play Console.
    [ -f "$KEYSTORE" ] || { echo "No release key at $KEYSTORE"; exit 1; }
    PEPK="${2:?Usage: scripts/dev.sh play-key path/to/pepk.jar path/to/encryption_public_key.pem}"
    PEM="${3:?Usage: scripts/dev.sh play-key path/to/pepk.jar path/to/encryption_public_key.pem}"
    [ -f "$PEPK" ] && [ -f "$PEM" ] || { echo "Can't find $PEPK or $PEM"; exit 1; }
    OUT="$(cd "$(dirname "$PEM")" && pwd)"
    docker run --rm -it --user "$(id -u):$(id -g)" -e HOME=/tmp \
      -v "$(dirname "$KEYSTORE")":/keys:ro -v "$(realpath "$PEPK")":/tools/pepk.jar:ro -v "$OUT":/play \
      "$IMAGE" java -jar /tools/pepk.jar --keystore="/keys/$(basename "$KEYSTORE")" --alias=pocketts \
      --output=/play/pocketts-play-signing-key.zip --include-cert --rsa-aes-encryption \
      --encryption-key-path="/play/$(basename "$PEM")"
    echo "Upload $OUT/pocketts-play-signing-key.zip in Play Console (it's encrypted for Google), then delete it."
    ;;
  *)
    sed -n '2,25p' "$0"
    exit 1
    ;;
esac
