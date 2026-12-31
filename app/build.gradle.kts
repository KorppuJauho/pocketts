import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.roborazzi)
}

// This machine's own settings (dev.env, never committed): where debug builds send their log.
val devEnv: Map<String, String> = rootProject.file("dev.env").takeIf { it.exists() }?.readLines()
    ?.mapNotNull { line -> line.trim().takeIf { it.isNotEmpty() && !it.startsWith("#") && "=" in it } }
    ?.associate { it.substringBefore('=').trim() to it.substringAfter('=').trim() }
    ?: emptyMap()

android {
    namespace = "io.github.korppujauho.pocketts"
    // Builds against Android 17's second update (37.2): newer Compose needs at least 37.1. Which phones can install
    // the app (minSdk) and which Android's behaviour it opts into (targetSdk) don't change with this.
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "io.github.korppujauho.pocketts"
        minSdk = 29
        targetSdk = 36
        versionCode = 15
        versionName = "1.11.1"
        // Phones (WebRTC's native code is large; these two cover practically every phone)
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
        // The name under the app's icon (test builds say so, apart from the real one; the app itself still says PocketTS)
        manifestPlaceholders["appLabel"] = "PocketTS"
    }

    // The release key: its file and passwords come from scripts/dev.sh release (asked each time), never from git
    val releaseKey = System.getenv("POCKETTS_KEYSTORE_FILE")?.let { file(it) }?.takeIf { it.exists() }
    signingConfigs {
        if (releaseKey != null) {
            create("release") {
                storeFile = releaseKey
                storePassword = System.getenv("POCKETTS_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("POCKETTS_KEY_ALIAS") ?: "pocketts"
                keyPassword = System.getenv("POCKETTS_KEY_PASSWORD") ?: System.getenv("POCKETTS_KEYSTORE_PASSWORD")
            }
        }
    }

    // Native code: RNNoise (the AI noise removal), downloaded and built by src/main/cpp/CMakeLists.txt
    ndkVersion = "29.0.14206865"
    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            // One that GitHub's runners have in their Android SDK, so the code scan (CodeQL) can build the app
            version = "3.31.5"
            // Next to the rest of the build (scripts/dev.sh), not in the source folder
            System.getenv("POCKETTS_BUILD_ROOT")?.takeIf { it.isNotEmpty() }?.let { buildStagingDirectory = file("$it/cxx") }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            manifestPlaceholders["appLabel"] = "PocketTStest"
            buildConfigField("String", "DEV_LOG_URL", "\"${devEnv["DEV_LOG_URL"].orEmpty()}\"")
            buildConfigField("boolean", "UPDATE_CHECK", "false")
        }
        release {
            // Smaller and faster: unused code and resources left out (proguard-rules.pro keeps what WebRTC needs)
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (releaseKey != null) signingConfig = signingConfigs.getByName("release")
            buildConfigField("String", "DEV_LOG_URL", "\"\"")
            // The GitHub release asks GitHub for newer versions (a Google Play build won't)
            buildConfigField("boolean", "UPDATE_CHECK", "true")
        }
        // The Google Play version: the release as an app bundle (bundlePlay), the same app and key, but without the
        // GitHub update check (Play updates it)
        create("play") {
            initWith(getByName("release"))
            matchingFallbacks += listOf("release")
            buildConfigField("boolean", "UPDATE_CHECK", "false")
        }
        // The release, shrunk the same way, but signed with the test key and sending its log like a test build:
        // to find what shrinking broke (scripts/dev.sh apk-shrunk). An app of its own (".shrunk").
        create("shrunk") {
            initWith(getByName("release"))
            applicationIdSuffix = ".shrunk"
            versionNameSuffix = "-shrunk"
            manifestPlaceholders["appLabel"] = "PocketTSshrunk"
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
            buildConfigField("String", "DEV_LOG_URL", "\"${devEnv["DEV_LOG_URL"].orEmpty()}\"")
            buildConfigField("boolean", "UPDATE_CHECK", "false")
        }
    }

    // The app's languages, listed for Android 13 and later (Settings › Apps › PocketTS › Language), from res/values-*
    androidResources {
        generateLocaleConfig = true
    }

    // Every language in every install from Google Play: the app's language can be chosen in its settings
    bundle {
        language { enableSplit = false }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
    lint {
        // A call that needs a newer Android than the app's minimum, without a version check, crashes on older phones
        // (1.9.0 on Android 10 and 11, #168). Fatal stops every release build on one, also the release workflow.
        fatal += "NewApi"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

/** What Settings › Advanced › About shows: this version's part of the changelog, and the app's license and terms. */
abstract class AboutAssets : DefaultTask() {
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) abstract val changelog: RegularFileProperty
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) abstract val license: RegularFileProperty
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) abstract val terms: RegularFileProperty
    @get:Input abstract val version: Property<String>
    @get:OutputDirectory abstract val output: DirectoryProperty

    @TaskAction
    fun write() {
        val lines = changelog.get().asFile.readLines()
        val from = lines.indexOfFirst { it == "## ${version.get()}" || it.startsWith("## ${version.get()} ") }
        // None when the changelog doesn't have the version (WhatsNewTest fails then, also in the release workflow)
        val part = if (from < 0) emptyList() else lines.drop(from + 1).takeWhile { !it.startsWith("## ") }
        val out = output.get().asFile
        out.resolve("whats-new.md").writeText(part.joinToString("\n").trim() + "\n")
        out.resolve("licenses").mkdirs()
        license.get().asFile.copyTo(out.resolve("licenses/pocketts.txt"), overwrite = true)
        // As plain text, each paragraph on one line: a phone wraps them to its own width
        val paragraphs = terms.get().asFile.readText().removePrefix("# ").trim().split(Regex("\\n\\s*\\n"))
        out.resolve("licenses/pocketts-terms.txt").writeText(paragraphs.joinToString("\n\n") { it.replace("\n", " ") } + "\n")
    }
}

androidComponents.onVariants { variant ->
    val about = tasks.register<AboutAssets>("aboutAssets${variant.name.replaceFirstChar { it.uppercase() }}") {
        changelog.set(rootProject.file("CHANGELOG.md"))
        license.set(rootProject.file("LICENSE"))
        terms.set(rootProject.file("ADDITIONAL_TERMS.md"))
        version.set(android.defaultConfig.versionName)
    }
    variant.sources.assets?.addGeneratedSourceDirectory(about, AboutAssets::output)
}

dependencies {
    implementation(project(":tsproto"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    implementation(libs.activity.compose)
    // Pictures: avatars, the server's icons (mostly SVG on TeamSpeak 6), pictures in the chat (also animated)
    implementation(libs.coil.compose)
    implementation(libs.coil.gif)
    implementation(libs.coil.svg)
    implementation(libs.coil.network)
    // Screen and camera streams (TeamSpeak 6's are WebRTC)
    implementation(libs.webrtc)

    // Screenshots of the screens, made on the build machine (scripts/dev.sh screenshots)
    testImplementation(libs.junit4)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.test.manifest)
}

roborazzi {
    outputDir.set(rootProject.file("docs/screenshots"))
}

tasks.withType<Test>().configureEach {
    // Robolectric reaches into Java internals that Java 21 keeps closed by default
    jvmArgs("--add-exports=java.base/jdk.internal.access=ALL-UNNAMED", "--add-opens=java.base/java.io=ALL-UNNAMED")
}
