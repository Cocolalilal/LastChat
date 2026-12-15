#!/usr/bin/env bash
set -euo pipefail
APK=$(find app/build/outputs/apk -name '*.apk' | head -1)
echo "Installing ${APK}"
test -n "${APK}"
adb install -r "${APK}"
mkdir -p docs/ios-parity-shots
PKG=lastchat.rikkafork.cocolal
ACT=me.rerere.rikkahub.RouteActivity
for screen in chat menu settings statistics image about avatar; do
  adb shell am force-stop "${PKG}" || true
  adb shell am start -n "${PKG}/${ACT}" --es lastchat_screenshot "${screen}"
  sleep 12
  adb exec-out screencap -p > "docs/ios-parity-shots/android-${screen}.png"
done
