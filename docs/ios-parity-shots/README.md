Screenshots for `docs/ios-parity.md`.

`android-*.png` and `android-avatarmotion.mp4` are Pixel 6 emulator
captures from the Ubuntu job in `.github/workflows/ios-build.yml` (API 34).
Animations stay off except for the avatar motion clip. The set is chat,
menu, settings, statistics, image generation, about, the frozen avatar
board, avatar motion, streaming, characters, providers, default models,
the attachment sheet, search providers, backup, and the avatar editor.

`ios-*.png` and `ios-avatarmotion.mp4` are produced by `.cirrus.yml` on
Cirrus CI's free public macOS VM. They are not in this folder until that
task runs. GitHub-hosted macOS runners are not used.

Do not treat a missing iOS PNG as a match.
