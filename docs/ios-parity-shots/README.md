Screenshots for `docs/ios-parity.md`.

`android-*.png` and `android-avatarmotion.mp4` are Pixel 6 emulator
captures from the Ubuntu job in `.github/workflows/ios-build.yml` (API 34).
Animations stay off except for the avatar motion clip. The set is chat,
menu, settings, statistics, image generation, about, the frozen avatar
board, avatar motion, streaming, characters, providers, default models,
the attachment sheet, search providers, backup, and the avatar editor.

`ios-*.png` are produced by `codemagic.yaml` on Codemagic's free
`mac_mini_m2` simulator build (unsigned, no Apple signing). Build
`6b229c671877e7c1ad83c8ab` published `ios-chat.png`, `ios-menu.png`,
`ios-settings.png`, `ios-statistics.png`, `ios-image.png`, and
`ios-about.png`. They are not in this folder yet. GitHub-hosted macOS
runners are not used.

Do not treat a missing iOS PNG as a match.
