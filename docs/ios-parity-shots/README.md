Screenshots for `docs/ios-parity.md`.

`android-*.png` are Pixel 6 emulator captures from the Ubuntu job in
`.github/workflows/ios-build.yml` (API 34, animations disabled except the
avatar motion clip). The seven files here are chat, menu, settings,
statistics, image generation, about, and the frozen avatar board.

`ios-*.png` and `ios-avatarmotion.mp4` are produced by `.cirrus.yml` on
Cirrus CI's free public macOS VM. They are not in this folder until that
task runs. GitHub-hosted macOS runners are not used.

Do not treat a missing iOS PNG as a match.
