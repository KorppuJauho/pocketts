# Changelog

## 1.11.1 (2026-12-26)

- **No crash when a headset disconnects:** with voices playing as a phone call, the app could close itself just as a
  headset disconnected. The voices now move to the loudspeaker or the earpiece. Found in Google Play's crash reports.
- **No crash when a connection ends at once:** the app could close itself when a connection ended right after it was
  started, for example after opening a link to a server that isn't there. Found in Google Play's crash reports.
- **Leaving while connecting:** leaving while the server's address was still being looked up connected to it anyway a
  moment later. Now it stays left.

## 1.11.0 (2026-12-26)

- **Light theme:** Settings › UI has Theme: Dark, Light, or Automatic, which follows the phone's dark mode. An updated
  app stays dark until another is chosen, and a new install starts with Automatic.
- **Size:** a slider in Settings › UI makes everything in the app smaller or larger, from 85 % to 125 %, on top of the
  phone's own display size.
- **Background picture:** a picture from the phone behind the screens, in Settings › UI. A frame chooses the part to
  show, and "Picture shows through" sets how much of it is seen through the boxes. The picture stays on the phone.
  Made by Kun-ov0.
- **Search:** the magnifier in the header finds people and channels, marks them in the channel list and jumps from one
  to the next. The one in Settings finds a setting on any tab, by its name or its explanation.
- **Places for the buttons:** Settings › UI › Buttons has two new choices for the microphone, sound and share buttons.
  In the header leaves more room for the channels and the chat, and Everything at the bottom puts the header there
  too, within reach of a thumb. "Buttons at the bottom" is now At the bottom, and whoever had it on keeps it.
- **Movable talk button:** the floating push-to-talk button can be dragged to either side and any height, and stays
  there. Holding it talks as before.
- **Clearer Settings:** each tab is in sections, with switches in place of ticks and shorter explanations. Admin
  functions moved from UI to General.
- **Unsent messages:** the channel chat and each private chat keep their own unsent text while connected, so text
  typed for one can't be sent to another.
- **Servers with S3 file storage:** a TeamSpeak 6 server can keep its files in S3 storage. On such a server, PocketTS
  now uses that storage for channel files, chat pictures, avatars and icons, as the TeamSpeak app does.
- **Connection info:** others who open your connection info in the TeamSpeak app see your ping, packet loss and
  bandwidth in place of zeros. Made by Kun-ov0.
- **Web banners:** a banner on a slow website gets more time to load, and is tried again when it fails.

## 1.10.1 (2026-12-17)

- **Server addresses with a port at hosting companies:** some hosts give a server a short address with a port, such
  as `ts.example.com:9270`, and their own TeamSpeak name service (TSDNS) says where the server really is. PocketTS now
  asks it when a port is typed too, as TeamSpeak's apps do, so those addresses connect. Reported on Reddit.

## 1.10.0 (2026-12-04)

- **Hardware talk button:** Settings › General's "Volume buttons are push-to-talk" is now Hardware talk button. Tick
  it and press the button to talk with: a volume button, a keyboard's or a remote's key, or a network radio's PTT
  button. In push-to-talk mode, holding it talks while the app is on screen. Whoever had the volume buttons on keeps
  them, and unticked, the chosen button is remembered. Suggested by mmolen84.
- **A radio's PTT button in the background:** with a network radio's PTT button chosen, it also talks with the screen
  off or another app in front, and its click isn't sent to the others. Tried on an Inrico TM-7 Plus by mmolen84.
- **Short screens:** on a phone turned sideways or a radio's small landscape screen, the server screen's buttons go
  into a column on the left, the connect screen has Favourites, Connect and Community as tabs, and Settings has its
  tabs on the left, so the channels, the chat and the settings keep the height. Suggested by mmolen84.
- **Addresses as web links:** a server address typed or pasted as `https://ts.example.com`, or with `TS3SERVER://` in
  capitals, connects. Suggested on Reddit.
- **Debug log:** a server's refusal names the missing permission, and devices without small windows
  (picture-in-picture) aren't asked for one any more.

## 1.9.1 (2026-11-21)

- **No crash on Android 10 and 11:** 1.9.0 closed itself on Android 10 and 11 as soon as the microphone started, so
  on every connect. Found by Alirelone.

## 1.9.0 (2026-11-19)

- **Several identities:** Settings › General has Identities, a box that folds like the favourite folders. Each
  identity has its own name and nickname, and the default one is starred. New identity makes one or imports one from
  a TeamSpeak export, and an identity's window makes it the default, exports it, raises its security level or deletes
  it. The connect form and Edit favourite choose which one connects, once there are two or more. The identity used
  so far carries over as the default. Suggested by imaliaz.
- **Groups:** with admin functions on, a person's menu (one's own too) has Groups: their server groups to tick, and
  their channel group in the channel they're in, each with the server's own icon. Groups beyond your permissions are
  greyed out, and the server's refusal shows in the window. Suggested on Reddit.
- **New channel below:** holding a channel offers New channel below, for anyone the server lets create channels. It
  goes right below the held channel, or last at that level when the server doesn't let you choose the place. A new
  channel is permanent or temporary with one switch, as in TeamSpeak 6. Suggested on Reddit.
- **Sound notifications:** Settings › Playback has its own section for event sounds. Each of 39 events can be switched
  off on its own, in six categories, and Listen plays its sound. Suggested in a Google Play review.
- **Sound packs:** a sound pack of your own can play in place of the tones: import a folder, a .zip or a
  .ts3_soundpack. TeamSpeak 3 packs (with a settings.ini) and TeamSpeak 5 and 6 packs both work, and a pack can have
  sounds for events the tones are quiet for, such as whispers and Away. PocketTS ships and downloads no pack; a guide
  in the repository says where to find one.
- **Settings without a Save button:** a change in Settings is kept as it's made, and Save & Apply is gone. The
  language has its own Apply, as it redraws the app, and turning the debug log off asks first, as that deletes it.
- **Tidier menus:** a channel's, a person's and the server's info, and an identity's window, show their facts in a
  compact form and their actions as a list.
- **Four more languages:** Italian, Ukrainian, Arabic and Persian, so PocketTS speaks fifteen. Arabic and Persian are
  written right to left; the button bar keeps its order, so push-to-talk stays on the right. A native speaker's
  review is welcome.
- **For developers:** a test build's crash trace reaches the test page also when the app crashes on its main thread.
  The debug log notes what the microphone hears (its loudest moment, exact digital silence, Android silencing it for
  another app) and, for each stream connection, the kinds of route each end found and which one worked, never the
  addresses.

## 1.8.0 (2026-11-15)

- **Voices play as:** Settings › Playback starts with one choice: Media, Phone call or At your ear. Under it, what
  the chosen way brings and costs is listed: the volume it follows (media or call), the sound quality, echo, and
  whether Bluetooth headphones' microphone works. Echo cancellation follows the choice (on with a phone call), so its
  checkbox in Capture is gone. Existing settings carry over as they were. On a phone that played call audio from its
  earpiece, choosing Phone call gives the loudspeaker another try. Suggested by JohnyCore.
- **Audio in use:** Settings › Playback shows, while connected, whether voices play as media or a phone call, the
  speaker or headphones they really play through, and the microphone that really records, as Android reports them.
  The debug log notes them too, with device names taken out.
- **Talking with the settings open:** voices go on while Settings is open, as in TeamSpeak's desktop client. A muted
  microphone still sends nothing, and the level bar keeps moving. From JohnyCore.
- **Three more languages:** Portuguese, Polish and Turkish, so PocketTS speaks eleven. Portuguese is written as in
  Brazil, and phones set to Portugal's Portuguese get it too. A native speaker's review is welcome.
- **For developers:** CONTRIBUTING.md and AGENTS.md give the rules for pull requests, also for coding agents, and a
  pull request template has a short checklist.

## 1.7.0 (2026-11-11)

- **Loudspeaker or earpiece:** Settings › Playback has "Voices play through", with Loudspeaker and Earpiece, followed
  at once while connected, and "Use connected headphones". With the earpiece the screen turns off at the ear, as in a
  phone call. The earpiece only plays as the phone's call audio, so echo cancellation is on with it.
- **Voices from the earpiece by mistake:** on some phones voices came from the earpiece with echo cancellation on,
  though the loudspeaker was meant. The loudspeaker is now asked for again once sound is running. A phone that still
  plays call audio from its earpiece plays voices as media instead, which is always the loudspeaker, with echo
  cancellation off and a notice saying so. Found by JohnyCore.
- **Favourites in folders:** favourites are shown in folders that fold shut. Edit favourite has a Folder choice (with
  "New folder…"), and a folder's header held opens Edit folder for its name and its place among the folders. A
  favourite held is dragged to another place, also into another folder. A favourite is removed in its edit window
  (the cross on its row is gone), and the Connect and Community panel folds shut to its bar. The favourites list on a
  server shows the folders too. Suggested by imaliaz.
- **A channel for each favourite:** Edit favourite has "Channel to join" (a name, or a path such as Games/Lobby) and
  that channel's password, kept encrypted. A channel that's renamed or moved later is found again. When the channel
  isn't there or its password is wrong, a warning says so: a TeamSpeak 6 server puts you in its default channel
  without a word. Links with a channel get the same warning. The idea is from chochrunius's fork.
- **TeamSpeak's community servers:** the connect panel has a Community page (a tap on its name, or a swipe) with
  TeamSpeak's six public community servers, one tap away.
- **Czech:** PocketTS in Czech, from chochrunius's translation. Settings › UI › Language is one row that opens the list
  of languages, instead of a button for each.
- **Tidier settings:** most explanations are behind an ⓘ next to their setting. Echo cancellation is named "Echo
  cancellation (phone call mode)", and its text says what that means for Bluetooth speakers and headphones.
- **Dialogs don't jump:** a dialog no longer moves on every character typed into a field the keyboard covers.
- **Connect screen:** its error shows under the header, in view also when connecting from a favourite (from
  chochrunius's fork), and a nickname saved in Settings shows in the form at once.

## 1.6.0 (2026-11-02)

- **Camera streams:** the camera has the app's own camera code now, which brings:
  - **Flashlight:** a button in the share bar lights the back camera (also a lens without a flash of its own, such as
    an ultra-wide, on phones that allow it); a new stream starts with it off, as with the ring light.
  - **Zoom:** pinch the big preview; the zoom shows for a moment, a double tap returns to 1×, and each camera keeps its
    own. On phones whose lenses work as one camera, zooming under 1× reaches the ultra-wide.
  - **Tap to focus:** tap the big preview to focus and set the exposure on that spot, with a ring where it was
    tapped; after a few seconds the camera follows the scene again. A button makes the big preview small.
  - **Lenses:** on phones that offer their back lenses apart, a button in the share bar shows the lens as its zoom
    ("0.6×", "1×") and switches to the next one during the stream.
  - **Losing the camera** to a call or another app ends the share with a message instead of a frozen picture.
  - The preview shows the picture as viewers see it, also with the turn locked.
- **AI noise removal:** Settings › Capture › AI noise removal (RNNoise) runs Xiph's RNNoise, a small neural network, on
  the microphone's sound before it's sent. It removes noise the phone's own noise removal lets through, such as
  keyboard clicks, a fan or a TV; with both on, keyboard clicks next to the phone are almost silent. It's off by
  default, and takes about a tenth of one processor core.
- **Talking while watching full screen:** a stream on the full screen covered the push-to-talk button. In push-to-talk
  mode the round talk button is in its bottom corner (and the whisper button above it while there's a whisper list),
  with the stream's own buttons. The full screen also has the stream's volume slider, not only sound on and off.
- **Debug log:** Settings › Advanced › Debug log keeps a log for bug reports on the phone, crashes included, with
  server addresses, names, messages and keys taken out (running numbers such as "server 1" tell them apart). Of the
  chat it notes only that a message was sent or arrived. The app never sends it: Share log hands it to
  the app you choose, Delete log removes it, and turning it off deletes it. Off by default. The privacy policy says
  what it holds, and a bug report template asks for it.
- **Easier to read and tap:** grey text is a little lighter, and the WATCH and main blue buttons a little darker, so
  their text reads easily; WATCH and the small crosses are bigger to tap. Disconnect is an icon like the star and the
  gear next to it.
- **Pasted ts3server:// links:** a `ts3server://` link pasted into the address field now joins its channel, with its
  channel and server passwords (a privilege key in it is asked about first, as when the link is opened). Only the
  server is kept as the address, so the link's passwords aren't saved with it. Connecting again after raising the
  security level keeps a link's channel and privilege key too. Both found by chochrunius.
- **Screen readers (TalkBack):** the talk and whisper buttons work with a double tap (once to start, again to stop),
  Microphone, Sound and Share say whether they're on or off, tabs say which is chosen and when there are unread
  messages, warnings and "is whispering to you" are read out, a person's row says when they're talking, and in the
  channel editor Move up and Move down change the order without dragging.
- **Smoother start:** PocketTS's own code is compiled ahead of time when the app is installed (a baseline profile),
  so starting, opening screens the first time and starting a stream are smoother. The log notes how long a start took.
- **Smoother in busy channels:** someone starting or stopping talking now redraws only their row in the channel list,
  not the whole screen (and not the chat at all), so a busy channel uses less of the phone.

## 1.5.0 (2026-10-28)

- **Whisper:** talk to chosen people or channels only, wherever they are. Tap someone and Whisper, or hold a channel
  and Whisper to channel, to put them on the whisper list; a Hold to whisper button then appears next to the others, and
  only the list hears you while it's held (in any voice activation mode). Someone whispering to you shows in the
  whisper colour, with a line saying so. The list lasts until you disconnect.
- **TeamSpeak invites:** invite links (`tmspk.gg/…`, made with "Create Invite" in the TeamSpeak app) open PocketTS,
  which looks the invite up from TeamSpeak's invite service and asks before connecting, with the server's name and
  the invited channel. An expired invite says so. Invites and `teamspeak://` links can also be pasted into the address
  field.
- **Privilege keys:** the server info window (tap the server's name) has a Privilege key button: paste a key from
  the server's admin to get the rights it carries, such as a server group. A used key says so; a refused one shows the
  server's answer.
- **Server nicknames with two addresses:** a nickname whose server has both an IPv4 and an IPv6 address (the
  nickname service then answers both) now connects, through IPv4.
- **Server icons:** SVG icons made with some editors (shapes turned with CSS transform-origin) show instead of
  staying blank, as do older servers' BMP and ICO icons; an icon that can't be shown leaves no empty gap.

## 1.4.0 (2026-10-24)

- **Channel info:** holding a channel shows its topic, how many are in it (and the limit), its type, voice codec and
  quality, talk power needed, password, and its description, with a Join button. With Settings › UI › Show admin
  functions on, it also has Edit (the channel's settings) and Arrange (the edit mode that holding a channel
  opened before).
- **A channel's files:** browse a channel's files (folders first, with sizes and dates) and save any file where you
  choose on the phone, with progress and Cancel. Upload sends any file from the phone into the open folder, New
  folder makes one, and holding a file or folder gives Download, Rename and Delete. Deleting always asks first (a
  folder goes with everything in it), and a name already there is only replaced when you say so. The server decides
  what you may see and change; a password channel's files need its remembered password.
- **Server nicknames:** a server's TeamSpeak nickname (such as `myclan`, without a dot) works as its address, looked
  up from TeamSpeak's nickname service as the TeamSpeak apps do. A name it doesn't know is tried as a normal address.
- **TeamSpeak links:** `ts3server://` and `teamspeak://` links from web pages and other apps open PocketTS, which
  asks before connecting (leaving the server you're on first). A link's port, server password and channel are used.
  A privilege key in a link is used only when you tick it, since it gives rights on that server.
- **Muted during phone calls:** when a phone call rings or starts, the microphone and sound go off (and the sound of
  a stream you watch), and come back on when it ends (what you muted yourself stays muted). A stream you share
  (screen or camera) pauses, the way TeamSpeak's own pause works, so viewers don't see the call or the phone at your
  ear. It needs no permission; Settings › General can turn it off.
- **Paused streams:** watching a stream its streamer paused says "Paused" instead of "Connecting…".
- **Notification buttons:** the connection's notification has Mute / Unmute (the microphone), Sound off / on and
  Disconnect, so you can use them without opening the app.
- **Credits:** [CREDITS.md](CREDITS.md) lists the people who have helped. The phone call muting, the share pause,
  the notification buttons and the links are based on Stefan3Dx's work.

## 1.3.0 (2026-10-23)

- **In seven languages:** English, Finnish, German, Spanish, French, Simplified Chinese and Russian. PocketTS follows
  the phone's language, or the one chosen in Settings › UI › Language (on Android 13 and later, the same choice as
  in Android's app settings).
  TeamSpeak's own words follow the TeamSpeak 5 client's translations. See [TRANSLATIONS.md](TRANSLATIONS.md) to
  help with corrections.
- **Screen share sound:** sharing the screen can carry what the phone plays, such as a video or a game ("Phone sound"
  in the share window, on by default). Some apps don't allow their sound to be recorded and stay silent. The
  channel's voices and the streams you watch are left out, so viewers don't hear the channel twice. The microphone
  isn't used for it, it keeps playing while you talk, and viewers hear it even with the phone's volume at zero. It
  can't be used while you watch a stream (the option is greyed out then).
- **Editing channels** (with Settings › UI › Show admin functions on): holding a channel opens edit mode. The channels
  wiggle; drag one to move it among its neighbours, tap one to change its name, description, type (permanent,
  semi-permanent or temporary), password, voice codec and quality, max users, or where it is in the tree. Add makes
  a new channel, and Delete always asks first, saying which sub-channels go too and how many people are moved out.
  The server decides who may.
- The channel list stays in the server's order when an admin elsewhere adds or moves a channel between others.
- **A stream's size:** drag the handle under a stream you watch to make it bigger or smaller (remembered). Pulled on
  past the top it shrinks to a small picture over the app that you can drag anywhere (tap it to bring it back). At
  first it takes at most 40 % of the screen, so the channels and the chat stay in view.
- **Buttons at the bottom** (Settings › UI): the microphone, sound, push-to-talk and share buttons and the
  Channels/Chat switch move to the bottom of the screen, within reach of your thumb. The round push-to-talk button
  stays above them, and they step aside while you type in the chat.
- The push-to-talk button is now the rightmost of the buttons, where a thumb reaches it most easily. The round
  push-to-talk buttons (in the app and over other apps) show the same talking person, since the microphone means
  muting.
- **For developers:** `scripts/dev.sh viewer up` starts a test viewer that watches every stream on the test
  server, logs what arrives and measures the delay (see [DEVELOPING.md](DEVELOPING.md)).

## 1.2.0 (2026-10-22)

- **Google Play:** a [privacy policy](PRIVACY.md), and a Play version built with each release (the same app and key,
  without the GitHub update check, since Play updates it).
- **Admin functions:** with Settings › UI › Show admin functions on (off by default), a person's menu also offers
  Move (to a channel from the server's tree; admins need no channel password), Kick (from the channel or from the
  server, with a reason they see) and Ban (10 minutes to permanently, with a reason). A ban works as in the TeamSpeak
  app: it covers the person's identity and IP address, and removes them at once. The server decides who may: without
  the permission the app says "You don't have permission to …" instead of the server's raw error.
- A new **UI** tab in Settings, before Advanced.
- **Security level:** a server that needs a higher identity security level than yours no longer just refuses. PocketTS
  says which level it needs, offers to raise yours, shows the progress with a Stop button, and connects again when it
  gets there. Settings › Advanced shows your level, and Raise level raises it to a level you choose, with an estimate
  of how long it takes on your phone. Raising keeps the same identity (groups and permissions stay), uses all but one
  of the phone's cores, and Stop keeps the level reached so far.
- All of the app's text is in string resources (`res/values/strings.xml`), with placeholders and plural forms, ready
  for translations. How a connection ended (kicked, banned, no answer…) is now said by the app, so it can be
  translated too.

## 1.1.0 (2026-10-22)

- **Several pictures at once:** choose up to 10 from the gallery. They show in a row above the message box, each can
  be taken off, and a photo from the camera joins the row too. They're sent one message each in order, with the
  words on the first, and the chat shows which one is being sent.
- **Save and share pictures:** a picture opened on the whole screen has Save (into the gallery, under
  Pictures/PocketTS) and Share (Android's share menu) next to the close button.
- **Smoother chat with pictures:**
  - A picture's place is kept for it while it loads (from its size the time before), so the chat no longer jumps.
  - The chat shows pictures only as big as it draws them, and tapping one opens the whole picture, sharp when zoomed
    in.
  - Chat lines are no longer drawn again each time someone starts or stops talking.
  - The same picture is downloaded only once at a time, and big pictures are read from the phone's copy as they're
    drawn instead of first all into memory.
- The chat opens at its newest line straight away, instead of scrolling down past the older ones.
- A wrong server address or port now says "Couldn't connect: no answer from the server. Check the address and port."
  instead of "Connection lost", and a name that doesn't exist says that no server was found at it.
- Releases are built by GitHub Actions from the tagged commit, with a build attestation: anyone can check that a
  release APK came from this repository (see SECURITY.md). Security problems can be reported privately.
- Test builds log how smoothly the screen draws (frames, late frames, the slowest) every 10 seconds.

## 1.0.0 (2026-10-21)

The first release.

- Release builds: signed with the release key and shrunk (about 23 MB instead of 86). Making the key and the release
  are `scripts/dev.sh keystore` and `scripts/dev.sh release` (see DEVELOPING.md).
- The GitHub version checks for updates once a day and shows a card on the connect screen when a newer one is out
  (Download opens its release page, Not now hides it until a later one). Off in Settings > General > Check for
  updates. Test builds don't check.
- Reworked sounds for switching channel, being moved, people joining and leaving, messages in and out, and streams
  starting and stopping: low, short and soft, in the style of the sound buttons' (no sliding pitch, which stuttered).
- Settings > General > "Keep the screen on": the screen stays on while connected and the app is open. While you share
  or watch a stream, it stays on anyway.
- A ring light when sharing the front camera: the share bar's sun button turns the screen to full brightness with a
  white frame around it, lighting your face.
- A camera stream without "Stream sound" sends no sound at all: the microphone went out on its sound line anyway.
- A lost connection is noticed within seconds: at once when the phone's network goes or changes (Wi-Fi off,
  airplane mode), else after 10 seconds without a word from the server (it was 30, and took about a minute).
- Reconnecting while the server still has the old connection (it allows your identity on only once, and drops a
  dead connection only after a while) tries again every 3 seconds, for up to two minutes, and says why it's waiting.
- The big share preview is drawn by a renderer of its own, fitted while drawing: it was still cut and stretched.
  The front camera's preview also stays upright when the phone turns.
- Camera streams can carry sound: tick "Stream sound" when sharing the camera (remembered). Viewers hear your
  microphone with the picture (echo removed, surroundings kept). It goes quiet while your microphone is muted and
  while you talk in the channel, so you're not heard twice; the share bar's microphone mark shows which. Without it,
  the stream has no sound and you talk in the channel as usual. The stream opens the microphone the same way the
  voice does (call mode with echo cancellation, else the ordinary microphone), so both hear you, from as far away.
- The big share preview isn't stretched any more (the picture kept the small preview's shape).
- Settings > Advanced > Identity: Wipe (with a warning first), Export and Import. Buttons lost their "…".
- Pictures (profile pictures and ones sent to the chat) are saved in plain sRGB colours, without a phone photo's
  embedded colour profile; with it, the TeamSpeak 6 app didn't show the profile picture.
- Sharing the front camera: your preview shows exactly what viewers see (it was mirrored like a selfie camera).
- A profile picture too big for the server (its max avatar file size, 200 KB as it comes) is sent again smaller,
  down to 96 × 96, before giving up with "This server allows only a very small profile picture, or none."
- A file or picture sent from the TeamSpeak app through myTeamSpeak shows as one short line ("TeamSpeak images
  aren't supported in PocketTS") instead of its raw note, in the chat and in notifications.
- Pictures sent from the app go into the channel's /PocketTS folder (they went into /webTS). Pictures in any folder
  still show.
- Channel passwords can be remembered: tick "Remember the password" when joining, and next time the channel joins with
  one tap. They're kept encrypted on the phone, per server. A refused password (mistyped, or changed on the server)
  shows the usual warning, is forgotten, and the password is asked again. Settings > Advanced > Channel passwords
  forgets them all.
- A password-protected channel is joined without asking when you're allowed to skip channel passwords (such as a
  server admin), as in the TeamSpeak app: the app tries without one first, and asks only if the server refuses.
- Channel banners fill their row: as tall as it, in their own proportions (never stretched), with what doesn't fit cut
  off on the right, which fades out.
- Settings fill nearly the whole screen and sit closer together (smaller checkboxes, sliders and gaps), so there's
  less scrolling.
- Typing in the chat: while the keyboard is open, the control buttons and the Channels / Chat switch step aside (and an
  attached picture gets smaller), so the message box stays in view.
- Spacer channels can be joined by tapping them when Settings > General > "Allow joining spacer channels" is on
  (some servers use one as their AFK channel). It's off at first, so a stray tap on a divider doesn't move you.
- The identity's import and export moved to Settings > Advanced.
- A picture for the channel chat shows as attached above the message box (with a button to remove it) and goes with
  the usual Send button, with any words typed under it, in one message (as the TeamSpeak app sends them). Taking a photo asks for the camera first
  instead of closing the app.
- The headset's button can be push-to-talk (Settings > General): one press starts talking, the next stops, also with
  the screen off.
- Commands to the server are spaced out a little, so busy servers don't refuse them as flooding. When one still is
  refused, it's sent again after the wait the server asks for.
- The server name has an icon like the channels: the server's own, or a plain server icon. Server info shows the
  server's banner also when it's a picture in the server's files.
- A new app icon: a headset peeking out of a blue pocket, with a one-colour version for Android's themed icons and a
  matching notification icon. The header shows it too.
- Exporting the identity warns first that the file is you on every server, then saves it as a file you choose (in
  the .ini format TeamSpeak apps open) instead of sharing it to an app. Import hides the identity while it's pasted.
- Sounds for events, made for the app (low, soft tones in the style of chat apps, not TeamSpeak's own): connecting and disconnecting, switching channel,
  people coming and going in your channel, messages, pokes, the microphone and sound buttons, and streams starting
  and stopping. On/off and volume in Settings > Playback.
- Popups and the person menu have a new rounded look, with an icon, pill buttons and softer fields.
- The app is now called **PocketTS** (it was MobileTS6), with a new app ID, `io.github.korppujauho.pocketts`. Android
  sees it as a new app: remove the old test build, and import your identity again if you exported it.
- Server names work as in TeamSpeak apps: the server's DNS entry first, then TeamSpeak's name service (TSDNS), then
  the name itself on port 9987.
- A dark look: a slim header, control buttons (microphone and sound on/off), the server box, channels as boxes
  with the people inside, a "YOU" badge, a glow for whoever is talking, mute, "can't talk here" and AFK marks, and
  channel spacers drawn as TeamSpeak draws them.
- Chat, under a Channels / Chat switch:
  - tabs for the channel and private conversations, with unread marks (no server chat: the TeamSpeak 6 app has none)
  - times and names, links you can tap, and **bold** and other styles (TeamSpeak's tags and Markdown-style marks)
  - join and leave lines worded like the TeamSpeak app's
- Tap a person for their menu: their volume for you (kept per person), poke, and private chat.
- Pokes show as cards until dismissed. When the app isn't on screen, pokes and private messages come as
  notifications.
- Talking:
  - the microphone, encoded as Opus with Android's own encoder, in the channel's codec
  - voice activation (with a level and a delay), push-to-talk, or continuous transmission
  - push-to-talk: a "Hold to talk" button and a floating button, and optionally the volume buttons
  - optionally the round talk button stays on screen over other apps (hold to talk, drag to move)
  - it keeps working with the screen off (the connection notification now also covers the microphone)
- Settings (General, Playback, Capture), behind the gear in the top right corner (also before connecting):
  - nickname
  - voice volume and a test sound
  - microphone volume, activation, and a level meter with the activation threshold
  - noise removal, echo cancellation and automatic gain
  - With echo cancellation on, voices play like a phone call (loudspeaker or headset).
- Pictures, through TeamSpeak's file transfer (the server's files):
  - avatars in the channel tree, the chat and the person menu (a myTeamSpeak picture when there's no avatar)
  - the server's icons for channels and the server, group badges, and TeamSpeak's built-in shields
  - channel banners, and the server's banner in its info
  - pictures in the chat (the TeamSpeak app's format), shown full screen with zoom
  - links to pictures shown as pictures, other links as an "Open" card
- Sending pictures to the channel chat: choose one or take a photo, see it, then send. Photos are turned the right
  way up and saved again, which leaves out what the camera wrote in them (such as where the photo was taken).
- Your own profile picture (Settings > General), fitted inside 320 × 320, or removed.
- Favourites: name, address, the nickname used there, the password (kept on this phone only), and one
  that connects automatically when the app opens (set in its edit window). The list shows a favourite's name when it has one.
  The star menu on the server screen switches servers or adds the one you're on.
- A lost connection (Wi-Fi to mobile data, a dead spot) reconnects by itself, keeping the chat; sooner when a
  network comes back.
- Away, with a message (tap yourself).
- Warnings (such as a refused password) show on a background of their own, can be closed, and go away by themselves.
- A favourite can have its own file transfer port (its Advanced part), for servers where it isn't the usual one.
- The TeamSpeak identity can be exported (shared) and imported from another TeamSpeak app (Settings > Advanced):
  pasted, or as the .ini file a TeamSpeak app saves (chosen with Android's file picker).
- The identity and the passwords the app keeps (the remembered server password, favourites' passwords and the relay
  password) are encrypted with a key that stays in the phone's Android Keystore. Ones saved by an earlier version are
  encrypted the first time they're read, so nothing is lost on update. If the saved identity can't be opened, the app
  says so and keeps it instead of quietly making a new one; Settings then offers Import or New identity.
- Moving to a new phone with Android's copy of app data brings the nickname, favourites and settings, but not the
  identity and passwords: they can't be opened on another phone. Export the identity first and import it on the new
  phone to stay the same user; otherwise the new phone makes a new identity.
- Chat history: channel chats, private chats (by the other person's identity) and join and leave lines
  are kept on the phone per server and shown again when you connect to the same server, with the day on lines from
  before today ("21:36 - Mon", "21:36 - 6 Oct"). At most 90 days and 300 lines per conversation; older lines go.
  Pokes aren't kept. It's encrypted with the same Keystore key as the passwords, left out of Android's backups and
  moves to a new phone, and simply starts over if it can't be opened. Settings > General > Clear chat history removes
  it. Closing a private chat's tab keeps its lines: they're back when the tab opens again.
- Screen and camera streams (TeamSpeak 6's):
  - WATCH someone streaming in your channel: in a box on the server screen with their sound (on/off, volume), a
    small window, and full screen turned the way the picture is (wide: sideways, tall: upright)
  - share your camera (front or back, 480p, 720p or 1080p, flip while sharing) or your screen; tap your small picture to
    make it bigger inside the share bar (a green bar with a live dot and round buttons)
  - the camera's picture stays upright for viewers however the phone is held, also with auto-rotate off; the
    rotate button locks the current turn instead. Your preview stays the right way up to you, and the
    round buttons' icons turn with the phone, as in a camera app
  - both cameras at once on phones that can: the back camera big and the front camera small in a corner (Swap
    switches them)
  - a watched stream keeps playing in a small window over other apps when you leave the app (or with the player's
    small-window button); closing the window stops watching
  - the TeamSpeak app can watch and be watched; the stream mark shows in every channel
  - streams use TeamSpeak's own STUN servers, plus an optional relay (TURN) server in Settings > Advanced
- Tapping the server name shows the server's info: welcome message, users, channels, age, website and version.
- Screenshots of the screens are made with example data (`scripts/dev.sh screenshots`).

- Connects to a TeamSpeak server with a nickname, an address and an optional server password. The
  TeamSpeak identity is created on first use and kept, in the format TeamSpeak apps export.
- Shows the channel tree and who is in each channel, with talking, away and muted states. Tap a channel to join it;
  password-protected channels ask for the password.
- Plays voice (Opus), also with the screen off or another app open. A notification shows the connection and has a
  Disconnect button.
- Builds and tests in Docker. The tests check the connection code against known-good results and against a
  real TeamSpeak server.
