# Credits

People who have helped make PocketTS. Thank you!

## Code and ideas

- **[Stefan3Dx](https://github.com/Stefan3Dx)**: muting during phone calls, pausing a screen share for privacy, the
  notification's buttons and opening TeamSpeak links, first made in
  [his fork](https://github.com/Stefan3Dx/pocketts/commit/7d11bea19aa38d032cb50f97bca9e5ddf0aa4f58).
- **[JohnyCore](https://github.com/JohnyCore)**: found that on some phones voices played from the earpiece with echo
  cancellation on, and suggested the loudspeaker and earpiece choice
  ([#129](https://github.com/KorppuJauho/pocketts/issues/129)). Suggested choosing media or a phone call in Playback
  ([#137](https://github.com/KorppuJauho/pocketts/issues/137)), and made talking go on while Settings is open
  ([#135](https://github.com/KorppuJauho/pocketts/pull/135)).
- **[chochrunius](https://github.com/chochrunius)**: found that a pasted `ts3server://` link lost its channel and
  passwords, and that connecting again after raising the security level lost a link's channel and privilege key, fixed
  in [their fork](https://github.com/chochrunius/pocketts/commit/9ca66a224c3d6e283689d826f660c40533d61b4e). Their fork
  also had the idea of a channel to join on each server, which became the favourites' channel, and showed the connect
  screen's error at the top ([commit](https://github.com/chochrunius/pocketts/commit/48e3359ed6)).
- **[imaliaz](https://github.com/imaliaz)**: the ideas for the favourites: folders that fold shut, arranging by
  dragging, removing only from the edit window, and a connect panel that can be put away
  ([#128](https://github.com/KorppuJauho/pocketts/issues/128)).
- **[Alirelone](https://github.com/Alirelone)**: found why 1.9.0 crashed on Android 10 and 11 when the microphone
  started, down to the missing Android version check
  ([#168](https://github.com/KorppuJauho/pocketts/issues/168)).
- **[mmolen84](https://github.com/mmolen84)**: asked for a radio's PTT button and a layout for small landscape screens,
  and tested both on an Inrico TM-7 Plus network radio. His logs showed how its button can talk with the screen off,
  and he found the button's click reaching the others
  ([#178](https://github.com/KorppuJauho/pocketts/issues/178)).
- **[Kun-ov0](https://github.com/Kun-ov0)**: made the background picture
  ([#199](https://github.com/KorppuJauho/pocketts/pull/199)) and the answer to others' connection info requests
  ([#200](https://github.com/KorppuJauho/pocketts/pull/200)).
- **[Dr1mH4X](https://github.com/Dr1mH4X)**: the notes in [tsclient-rs](https://github.com/Dr1mH4X/tsclient-rs) on
  TeamSpeak 6's S3 file transfer (its commands, and where avatars and icons live there), which PocketTS's S3 support
  follows.
- **[chadillac3006](https://github.com/chadillac3006)**: found and fixed in their fork,
  [Teamsheep](https://github.com/chadillac3006/pocketts): connecting over a slow network, threads left behind by ended
  connections, streams waiting for each other, where the chat and the settings scroll to, the debug log's last lines,
  voices staying behind after a pause in the network, a new private chat showing the channel's, a crash as a stream
  ends, and failed files without a word in the debug log on what failed.

## Translations

- **[chochrunius](https://github.com/chochrunius)**: the Czech translation, first made in
  [their fork](https://github.com/chochrunius/pocketts/commit/b0958cce78).

## Testers

Everyone in the Google Play closed test, and everyone who reports problems and ideas in the
[issues](https://github.com/KorppuJauho/pocketts/issues).

Contributions are welcome: open an issue or a pull request, or share an idea in the
[discussions](https://github.com/KorppuJauho/pocketts/discussions). Translation corrections are welcome too (see
[TRANSLATIONS.md](TRANSLATIONS.md)).
