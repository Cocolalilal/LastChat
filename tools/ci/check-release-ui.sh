#!/usr/bin/env bash
# Post-install UI smoke on a fresh disposable GitHub API35 emulator only.
# Run after tools/ci/check-release-startup.sh.
# bash tools/ci/check-release-ui.sh stable [evidence-directory]
# bash tools/ci/check-release-ui.sh --self-test
set -Eeuo pipefail

ui() {
  PYTHONUTF8=1 python3 - "$@" <<'PY'
import re, sys, xml.etree.ElementTree as ET
cmd=sys.argv[1]
def box(e):
    m=re.fullmatch(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]",e.get("bounds",""))
    if not m: return None
    x,y,X,Y=map(int,m.groups())
    return (x,y,X,Y) if X-x>=4 and Y-y>=4 and X<=10000 and Y<=10000 else None
def local(e,p):
    return e.get("package")==p and e.get("visible-to-user","true")!="false" and box(e)!=None
def chain(e,parents):
    while e is not None:
        yield e
        e=parents.get(e)
def enabled(nodes):
    return all(e.get("enabled","true")!="false" and e.get("visible-to-user","true")!="false" for e in nodes)
def matches(e,labels):
    return any(
       (bool(re.fullmatch(r"View model history \([0-9]+\)",v)) if l=="@history_count" else v==l)
       for v in (e.get("text",""),e.get("content-desc","")) for l in labels)
def find(root,p,labels):
    return any(local(e,p) and matches(e,labels) for e in root.iter("node"))
def point(root,p,labels,scroll=False):
    parents={c:e for e in root.iter() for c in e}
    found=set()
    for e in root.iter("node"):
        if not local(e,p): continue
        ancestors=list(chain(e,parents))
        if not enabled(ancestors): continue
        x,y,X,Y=box(e)
        if scroll:
            if e.get("scrollable")=="true" and X-x>=100 and Y-y>=160:
                mid=(x+X)//2
                found.add((mid,y+int((Y-y)*.8),mid,y+int((Y-y)*.28)))
            continue
        if not matches(e,labels): continue
        target=next((q for q in ancestors if local(q,p) and q.get("clickable")=="true"),None)
        if target is None: continue
        a,b,A,B=box(target)
        x,y,X,Y=max(x,a),max(y,b),min(X,A),min(Y,B)
        if X-x>=4 and Y-y>=4: found.add(((x+X)//2,(y+Y)//2))
    return next(iter(found)) if len(found)==1 else None
def foreground(text,p):
    return any(re.search(r"\b(?:topResumedActivity|mResumedActivity)\s*[:=].*?\b"+re.escape(p)+r"/[\w.$]+",l) for l in text.splitlines())
if cmd=="self-test":
    p="lastchat.rikkafork.cocolal"
    r=ET.fromstring(f"""<hierarchy><node package="{p}" bounds="[0,0][1080,2200]">
      <node package="{p}" bounds="[16,100][1040,1960]" scrollable="true">
        <node package="{p}" text="Settings" bounds="[20,220][300,300]" clickable="true"/>
        <node package="{p}" bounds="[20,400][1000,530]" clickable="true"><node package="{p}" text="Providers" bounds="[40,420][240,490]"/></node>
        <node package="{p}" text="Live voice" bounds="[10,540][500,620]" clickable="true" enabled="false"/>
        <node package="{p}" text="View model history (0)" bounds="[20,640][700,720]" clickable="true"/>
        <node package="{p}" content-desc="Messages" bounds="[20,740][120,840]" clickable="true"/>
        <node package="{p}" text="Hidden" bounds="[0,0][0,0]" clickable="true"/>
        <node package="{p}" text="Hidden2" bounds="[20,850][100,950]" clickable="true" visible-to-user="false"/>
        <node package="com.android.permissioncontroller" text="Settings" bounds="[0,1200][160,1380]" clickable="true"/>
      </node></node></hierarchy>""")
    assert point(r,p,["Settings"])==(160,260)
    assert point(r,p,["Providers"])==(140,455)
    assert point(r,p,["Messages"])==(70,790)
    assert point(r,p,["@history_count"])==(360,680)
    assert point(r,p,["Live voice"]) is None
    assert point(r,p,["Hidden"]) is None
    assert point(r,p,["Hidden2"]) is None
    assert point(r,p,["Provider"]) is None
    assert point(r,p,["Settings","Providers"]) is None
    assert find(r,p,["Live voice"])
    assert point(r,p,[],True)==(528,1588,528,620)
    assert foreground("topResumedActivity=ActivityRecord{a u0 "+p+"/.RouteActivity t9}",p)
    assert not foreground("mResumedActivity: ActivityRecord{a u0 "+p+".dev/.RouteActivity t9}",p)
    assert not foreground("mResumedActivity: ActivityRecord{a u0 com.android.settings/.Settings t9}",p)
    assert not foreground("Hist #0: "+p+"/.RouteActivity",p)
    print("UI XML parser fixtures: 15/15 passed")
    sys.exit(0)
path=sys.argv[2]
if cmd=="png":
    with open(path,"rb") as f: ok=f.read(8)==bytes([137,80,78,71,13,10,26,10])
    sys.exit(0 if ok else 1)
p=sys.argv[3]
if cmd=="foreground":
    sys.exit(0 if foreground(open(path,encoding="utf-8",errors="replace").read(),p) else 1)
try: root=ET.parse(path).getroot()
except (OSError,ET.ParseError): sys.exit(1)
labels=sys.argv[4:]
if cmd=="find": sys.exit(0 if find(root,p,labels) else 1)
q=point(root,p,labels,cmd=="scroll")
if q is None: sys.exit(1)
print(*q)
PY
}
if [[ "${1:-}" == --self-test ]]; then ui self-test; exit 0; fi
flavor="${1:-stable}"
case "$flavor" in stable) app=lastchat.rikkafork.cocolal;; dev) app=lastchat.rikkafork.cocolal.dev;; *) exit 2;; esac
out="${2:-release-ui-smoke-logs/$flavor}"
[[ "${GITHUB_ACTIONS:-}" == true && "${RUNNER_OS:-}" == Linux ]] || { echo "Fresh disposable GitHub CI emulator required."; exit 2; }
for cmd in adb timeout python3 awk grep; do command -v "$cmd" >/dev/null || exit 2; done
mapfile -t devices < <(timeout 15s adb devices | awk 'NR>1 && NF>=2 {print $1" "$2}')
[[ ${#devices[@]} -eq 1 && "${devices[0]}" =~ ^(emulator-[0-9]+)[[:space:]]device$ ]] || { echo "Expected exactly one online emulator."; exit 2; }
serial="${BASH_REMATCH[1]}"
ad() { timeout --kill-after=2s 20s adb -s "$serial" "$@"; }
[[ "$(ad shell getprop ro.kernel.qemu | tr -d '\r')" == 1 ]] || exit 2
[[ "$(ad shell getprop ro.build.version.sdk | tr -d '\r')" == 35 ]] || exit 2
mkdir -p -- "$out"
printf 'stage\tresult\tdetail\n' > "$out/status.tsv"
record() { printf '%s\t%s\t%s\n' "$1" "$2" "$3" | tee -a "$out/status.tsv"; }
skip() { record "$1" "NOT FOUND" "$2"; }
die() { record "$1" FAIL "$2"; exit 1; }
deadline=$((SECONDS+300))
budget() { (( SECONDS < deadline )); }
remote="/data/local/tmp/lastchat-ui-smoke-$flavor.xml"
started=0
cleanup() {
  local rc=$?
  trap - EXIT
  set +e
  if (( started )); then
    ad logcat -d -b crash > "$out/final-crash.txt" 2>&1
    local report_rc=$?
    ad shell dumpsys activity activities > "$out/final-activities.txt" 2>&1
    ad shell pidof "$app" > "$out/final-pid.txt" 2>&1
    ad exec-out screencap -p > "$out/final-screen.png" 2>/dev/null
    if (( report_rc != 0 )); then record process FAIL "Crash log inaccessible"; rc=1
    elif grep -Fq "Process: $app," "$out/final-crash.txt" || grep -Fq "Process: $app:" "$out/final-crash.txt"; then record process FAIL "Crash log names tested app"; rc=1
    elif ! grep -Eq '^[[:space:]]*[0-9]+([[:space:]][0-9]+)*[[:space:]]*$' "$out/final-pid.txt"; then record process FAIL "Process not alive at final observation"; rc=1
    else record process PASS "Process alive and no tested-app crash in captured crash buffer"; fi
    ad shell rm -f "$remote" >/dev/null 2>&1
    ad shell am force-stop "$app" >/dev/null 2>&1
  fi
  exit "$rc"
}
trap cleanup EXIT
ad shell pm path "$app" | grep -q '^package:' || die install "APK not installed by startup smoke"
ad shell am force-stop "$app" >/dev/null
# Isolated emulator only; no account or provider is configured by this script.
ad logcat -b crash -c >/dev/null
started=1
ad shell am start -W -n "$app/me.rerere.rikkahub.RouteActivity" > "$out/launch.txt" 2>&1 || die startup "ADB launch failed"
grep -Eq 'Status:[[:space:]]*ok' "$out/launch.txt" || die startup "Android did not return Status: ok"

snapshot() {
  local n="$1"; LAST=""
  budget || return 1
  ad exec-out screencap -p > "$out/$n.png" 2>/dev/null && ui png "$out/$n.png" || return 1
  ad shell dumpsys activity activities > "$out/$n-activities.txt" 2>&1 &&
    ui foreground "$out/$n-activities.txt" "$app" || return 1
  ad logcat -d -b crash > "$out/$n-crash.txt" 2>&1 || return 1
  ! grep -Fq "Process: $app," "$out/$n-crash.txt" || return 1
  ad shell rm -f "$remote" >/dev/null || return 1
  ad shell uiautomator dump "$remote" > "$out/$n-uiautomator.txt" 2>&1 || return 1
  ad exec-out cat "$remote" > "$out/$n.xml" 2>/dev/null || return 1
  [[ -s "$out/$n.xml" ]] || return 1
  LAST="$out/$n.xml"
}
show() {
  local n="$1"; shift
  for i in 1 2 3; do
    budget || return 1
    if snapshot "$n-$i" && ui find "$LAST" "$app" "$@"; then record "$n" PASS "Verified actual UI; evidence $n-$i.png and XML"; return 0; fi
    sleep 2
  done
  return 1
}
tap() {
  local n="$1" l="$2" p x y
  # Allow-list only passive navigation; never permit a send/test/login/
  # purchase or permission dialog control. No unlabeled icons.
  case "$l" in "Skip intro"|"Messages"|"Settings"|"Providers"|"NVIDIA NIM"|"@history_count"|"More Options"|"Scheduled tasks"|"Cancel") ;; *) return 1;; esac
  snapshot "$n" || return 1
  p=$(ui tap "$LAST" "$app" "$l") || return 1
  read -r x y <<< "$p"
  [[ "$x" =~ ^[0-9]+$ && "$y" =~ ^[0-9]+$ ]] || return 1
  ad shell input tap "$x" "$y" >/dev/null
}
back() { snapshot "$1" && ad shell input keyevent KEYCODE_BACK >/dev/null; }
scroll() {
  local n="$1" heading="$2" p a b c d
  snapshot "$n" && ui find "$LAST" "$app" "$heading" || return 1
  p=$(ui scroll "$LAST" "$app") || return 1
  read -r a b c d <<< "$p"
  ad shell input swipe "$a" "$b" "$c" "$d" 450 >/dev/null
}

show cold-start "Skip intro" "Messages" "New Message" "Message" || die cold-start "No verified foreground onboarding/chat UI"
if ui find "$LAST" "$app" "Skip intro"; then
  if tap skip-intro "Skip intro"; then
    show chat-after-onboarding "Messages" "New Message" "Message" || die chat-after-onboarding "Tapped Skip intro but no chat UI observed"
  else skip onboarding-skip "Visible label not uniquely actionable"; fi
fi
# Native Settings drawer; verify named app content, not title alone.
if tap drawer "Messages" && tap open-settings "Settings" && show settings "General Settings" "Default Models" "Providers" "Models & Services"; then
  providers=0
  if tap open-providers "Providers"; then providers=1; else
    for i in 1 2; do if scroll "settings-scroll-$i" "Settings" && tap "open-providers-$i" "Providers"; then providers=1; break; fi; done
  fi
  if (( providers )) && show providers "Model Providers"; then
    if tap open-nvidia "NVIDIA NIM" && show nvidia-detail "NVIDIA model history" "Configuration" "Models"; then
      history=0
      if tap open-history "@history_count"; then history=1; else
        for i in 1 2; do if scroll "provider-scroll-$i" "NVIDIA NIM" && tap "open-history-$i" "@history_count"; then history=1; break; fi; done
      fi
      if (( history )); then
        if show model-history "No model attempts recorded yet." "Clear history"; then tap close-history "Cancel" || true
        else skip model-history "History dialog content not verified"; fi
      else skip model-history "Named history button absent/disabled/ambiguous"; fi
      # Preview-only run: never click any model health/test action.
      if snapshot model-health-entry && ui find "$LAST" "$app" "Test all text models"; then
        record model-health "NOT OPENED" "Named test entry visible in evidence; no live provider call made"
      else skip model-health "Unlabeled or absent entry; no network probe"; fi
      back close-provider || true
    else
      skip model-history "No verified NVIDIA NIM provider detail; no provider added"
      skip model-health "NVIDIA provider prerequisite missing"
    fi
    back close-provider-list || true
  else
    skip providers "Provider navigation unavailable"
    skip model-history "Provider prerequisite missing"
    skip model-health "Provider prerequisite missing"
  fi
  back close-settings || true
else
  skip settings "Exact drawer/settings target unavailable"
  skip providers "Settings prerequisite missing"
  skip model-history "Provider prerequisite missing"
  skip model-health "Provider prerequisite missing"
fi
# Fresh install may legitimately have a disabled schedule or voice item. Never
# send a synthetic chat or configure a model to enable optional pages.
if tap open-chat-options "More Options" && show chat-options "Scheduled tasks" "Live voice"; then
  if tap open-schedule "Scheduled tasks"; then
    if show schedule "Add task" "New task" "Create task"; then back close-schedule || true
    else skip schedule "Schedule controls not verified"; fi
    tap reopen-chat-options "More Options" || true
  else skip schedule "Menu item absent/disabled; no chat sent"; fi
  # Voice preview is evidence-only. Do not open this action, request mic,
  # arm wake word, or take a step that could begin recording.
  if snapshot live-voice-entry && ui find "$LAST" "$app" "Live voice"; then
    record live-voice "NOT OPENED" "Menu entry visible in evidence; no mic permission or voice action"
  else skip live-voice "Missing or gated entry"; fi

else
  skip chat-options "Known toolbar/menu labels not available"
  skip schedule "Menu prerequisite missing"
  skip live-voice "Menu prerequisite missing"
fi

