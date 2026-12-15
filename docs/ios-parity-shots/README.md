Screenshots for `docs/ios-parity.md` land here.

`ios-chat.png`, `ios-menu.png`, `ios-settings.png`, `ios-statistics.png`,
`ios-image.png`, and `ios-about.png` come from the iOS Simulator job in
`.github/workflows/ios-build.yml`. The matching `android-*.png` files come
from the Android emulator job. Both jobs upload the same files as workflow
artifacts.

The Linux agent environment cannot boot Xcode or an emulator, so this folder
stays empty of PNGs until that workflow runs.
