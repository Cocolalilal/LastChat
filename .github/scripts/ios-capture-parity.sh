#!/usr/bin/env bash
# Capture LastChat simulator screens without simctl openurl.
# Launch arguments (--screen=) are the only navigation signal, so iOS does
# not present the "Open in LastChat?" dialog.
# Extra screens: assistants (Characters list), display (Advanced Settings),
# providers, and attachments (chat Camera / Photos / Files sheet).
set -euo pipefail

APP=${1:?app bundle}
BUNDLE_ID=${BUNDLE_ID:?}
ROOT=${ROOT:-.}
SHOT_DIR="$ROOT/docs/ios-parity-shots"
REPORT="$ROOT/lastchat-screenshot-report.txt"
mkdir -p "$SHOT_DIR" "$ROOT/ios-crash-reports"
: > "$REPORT"

# Prefer an iPhone on the iOS 18 runtime that ships with the default Xcode.
# simctl lists every installed runtime, and a newer runtime is not required.
DEVICE_LINE=$(xcrun simctl list devices available | awk '
  /-- iOS 18/ { use=1; next }
  /-- / { use=0 }
  use && /iPhone 16 / && !line { line=$0 }
  END { if (line) print line }
')
if [ -z "$DEVICE_LINE" ]; then
  DEVICE_LINE=$(xcrun simctl list devices available | awk '/iPhone/ && !line { line=$0 } END { if (line) print line }')
fi
UDID=$(printf '%s\n' "$DEVICE_LINE" | sed -E 's/.*\(([0-9A-Fa-f-]+)\).*/\1/')
echo "Simulator: $DEVICE_LINE" | tee -a "$REPORT"
test -n "$UDID"
xcrun simctl boot "$UDID" || true
xcrun simctl bootstatus "$UDID" -b
xcrun simctl install "$UDID" "$APP"

failed=0
LAST_CONTAINER=""
capture_appearance() {
  local appearance=$1
  xcrun simctl ui "$UDID" appearance "$appearance"
  echo "appearance=$appearance" | tee -a "$REPORT"
  xcrun simctl terminate "$UDID" "$BUNDLE_ID" || true
  xcrun simctl launch "$UDID" "$BUNDLE_ID" >/dev/null 2>&1 || true
  sleep 2
  xcrun simctl terminate "$UDID" "$BUNDLE_ID" || true
  sleep 2
  local reference="/tmp/ios-home-reference-${appearance}.png"
  xcrun simctl io "$UDID" screenshot "$reference"

  local screen
  for screen in chat menu settings statistics image about assistants assistants-swipe display display-on providers provider-detail attachments attachments-full; do
    xcrun simctl terminate "$UDID" "$BUNDLE_ID" || true
    sleep 1
    local container ready_file
    container=$(xcrun simctl get_app_container "$UDID" "$BUNDLE_ID" data || true)
    ready_file="$container/Library/Application Support/LastChat/screenshot-ready"
    rm -f "$ready_file" || true
    set +e
    local launch_out launch_status
    launch_out=$(SIMCTL_CHILD_LASTCHAT_SCREENSHOT="$screen" \
      xcrun simctl launch "$UDID" "$BUNDLE_ID" --screen="$screen" 2>&1)
    launch_status=$?
    set -e
    echo "$launch_out" | tee -a "$REPORT"
    local pid
    pid=$(printf '%s\n' "$launch_out" | awk 'NF { print $NF }' | tail -1)
    if [ "$launch_status" -ne 0 ]; then
      echo "launch failed for $appearance $screen" | tee -a "$REPORT"
      failed=1
    fi
    local ready=0 try
    for try in 1 2 3 4 5 6 7 8 9 10 11 12 13 14 15 16 17 18 19 20; do
      container=$(xcrun simctl get_app_container "$UDID" "$BUNDLE_ID" data || true)
      ready_file="$container/Library/Application Support/LastChat/screenshot-ready"
      if [ -n "$container" ] && [ -f "$ready_file" ] && grep -qx "$screen" "$ready_file"; then
        ready=1
        break
      fi
      if [ -n "${pid:-}" ] && ! kill -0 "$pid" 2>/dev/null; then
        echo "pid $pid exited before $appearance $screen was ready" | tee -a "$REPORT"
        break
      fi
      sleep 2
    done
    sleep 2
    local shot="$SHOT_DIR/ios-${appearance}-${screen}.png"
    xcrun simctl io "$UDID" screenshot "$shot" || failed=1
    local alive=0
    if [ -n "${pid:-}" ] && kill -0 "$pid" 2>/dev/null; then
      alive=1
    fi
    if [ -n "$container" ]; then
      LAST_CONTAINER="$container"
    fi
    echo "screen=${appearance}/${screen} ready=$ready alive=$alive pid=${pid:-}" | tee -a "$REPORT"
    if [ "$ready" -ne 1 ] || [ "$alive" -ne 1 ]; then
      echo "LastChat was not the foreground app for $appearance $screen" | tee -a "$REPORT"
      failed=1
    fi
    set +e
    python3 "$ROOT/.github/scripts/ios-shot-is-home.py" "$reference" "$shot" | tee -a "$REPORT"
    local shot_status=${PIPESTATUS[0]}
    set -e
    if [ ! -s "$shot" ]; then
      echo "screenshot file is missing for $appearance $screen" | tee -a "$REPORT"
      failed=1
    elif [ "$shot_status" -eq 1 ]; then
      echo "screenshot for $appearance $screen is still the home screen" | tee -a "$REPORT"
      failed=1
    elif [ "$shot_status" -ne 0 ]; then
      echo "screenshot compare failed for $appearance $screen status=$shot_status" | tee -a "$REPORT"
      failed=1
    fi
  done
}

capture_appearance light
capture_appearance dark

xcrun simctl spawn booted log show --last 30m --style compact \
  --predicate 'process == "LastChatIOS"' > "$ROOT/ios-simulator.log" || true
xcrun simctl spawn booted log show --last 30m --style compact \
  --predicate 'eventMessage CONTAINS "LASTCHAT_"' > "$ROOT/ios-lastchat-signals.log" || true
{
  echo "===== LASTCHAT signals ====="
  grep -E 'LASTCHAT_|Keychain|Uncaught|Fatal|abort|Terminated' \
    "$ROOT/ios-simulator.log" "$ROOT/ios-lastchat-signals.log" || true
} | tee -a "$REPORT"
find "$HOME/Library/Logs/DiagnosticReports" -type f \
  \( -name 'LastChat*' -o -name '*LastChatIOS*' \) -mmin -120 \
  -exec cp {} "$ROOT/ios-crash-reports/" \; || true
if [ -n "$LAST_CONTAINER" ] && [ -f "$LAST_CONTAINER/Library/Application Support/LastChat/screenshot-crash" ]; then
  echo "===== screenshot-crash =====" | tee -a "$REPORT"
  head -c 2500 "$LAST_CONTAINER/Library/Application Support/LastChat/screenshot-crash" | tee -a "$REPORT" || true
  echo | tee -a "$REPORT"
fi

if [ "$failed" -ne 0 ]; then
  echo "Parity screenshots did not show LastChat in the foreground." | tee -a "$REPORT"
  exit 1
fi
echo "Parity screenshots passed." | tee -a "$REPORT"
