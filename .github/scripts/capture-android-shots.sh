#!/usr/bin/env bash
set -euo pipefail
APK=$(find app/build/outputs/apk -name '*.apk' | head -1)
echo "Installing ${APK}"
test -n "${APK}"
adb install -r "${APK}"
adb shell settings put global hide_error_dialogs 1 || true
mkdir -p docs/ios-parity-shots
PKG=lastchat.rikkafork.cocolal
ACT=me.rerere.rikkahub.RouteActivity
dismiss_anr() {
  adb shell uiautomator dump /sdcard/uidump.xml >/dev/null 2>&1 || return 0
  adb exec-out cat /sdcard/uidump.xml > /tmp/uidump.xml 2>/dev/null || return 0
  python3 - << 'PY' || true
import re
import subprocess
import xml.etree.ElementTree as ET
try:
    root = ET.parse("/tmp/uidump.xml").getroot()
except Exception:
    raise SystemExit(0)
for node in root.iter("node"):
    if node.attrib.get("text") != "Wait":
        continue
    match = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.attrib.get("bounds", ""))
    if not match:
        continue
    x1, y1, x2, y2 = (int(v) for v in match.groups())
    subprocess.check_call(["adb", "shell", "input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2)])
    break
PY
}

for screen in chat menu settings statistics image about avatar avatarmotion streaming assistants providers models attachments search backup avatareditor; do
  adb shell am force-stop "${PKG}" || true
  adb logcat -c || true
  if [ "${screen}" = "avatarmotion" ]; then
    adb shell settings put global animator_duration_scale 1 || true
    adb shell settings put global transition_animation_scale 1 || true
    adb shell settings put global window_animation_scale 1 || true
  fi
  adb shell am start -W -n "${PKG}/${ACT}" --es lastchat_screenshot "${screen}"
  if [ "${screen}" = "avatarmotion" ]; then
    sleep 2
    adb shell screenrecord --time-limit 3 /sdcard/avatarmotion.mp4 || true
    adb pull /sdcard/avatarmotion.mp4 "docs/ios-parity-shots/android-avatarmotion.mp4" || true
  else
    sleep 12
  fi
  dismiss_anr
  sleep 1
  adb exec-out screencap -p > "docs/ios-parity-shots/android-${screen}.png"
  adb logcat -d -t 400 AndroidRuntime:E '*:S' > "docs/ios-parity-shots/android-${screen}.log" || true
done
