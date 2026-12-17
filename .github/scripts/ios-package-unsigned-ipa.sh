#!/usr/bin/env bash
# Package an already-built unsigned iphoneos .app as a zip IPA.
# The archive root is Payload/<App>.app. No Apple signing.
set -euo pipefail

APP=${1:?app bundle}
OUT=${2:?ipa path}
IDENTITY=${3:-LastChat-ios-identity.txt}
BIN="$APP/LastChatIOS"
test -d "$APP"
test -x "$BIN" || test -f "$BIN"
{
  echo "bundle_id=$(/usr/libexec/PlistBuddy -c 'Print :CFBundleIdentifier' "$APP/Info.plist")"
  echo "minimum_os=$(/usr/libexec/PlistBuddy -c 'Print :MinimumOSVersion' "$APP/Info.plist")"
  echo "architectures=$(lipo -archs "$BIN")"
} | tee "$IDENTITY"
rm -rf /tmp/ipa-root
mkdir -p /tmp/ipa-root/Payload
cp -R "$APP" /tmp/ipa-root/Payload/
rm -f "$OUT"
ditto -c -k --keepParent /tmp/ipa-root/Payload "$OUT"
# head closes the pipe. unzip then exits 141, which fails under pipefail.
set +o pipefail
unzip -l "$OUT" | head -30
set -o pipefail
test -s "$OUT"
unzip -l "$OUT" | grep -q 'Payload/LastChatIOS.app/'
echo "Wrote $OUT"
