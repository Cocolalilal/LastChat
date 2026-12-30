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
    # Compose can flatten the caption and description of a single clickable row.
    def hit(v,l):
        if l=="@history_count": return bool(re.fullmatch(r"View model history \([0-9]+\)",v))
        if l in ("@permission_row","@prompt_row","@style_anchor"):
            title={"@permission_row":"Accessibility permission","@prompt_row":"Prompt","@style_anchor":"Adaptive"}[l]
            return v==title or v.startswith((title+"\n",title+", "))
        return v==l
    return any(hit(v,l) for v in (e.get("text",""),e.get("content-desc","")) for l in labels)
def find(root,p,labels):
    def has(*wanted):
        return any(local(e,p) and matches(e,wanted) for e in root.iter("node"))
    vals=[v for e in root.iter("node") if local(e,p)
          for v in (e.get("text",""),e.get("content-desc","")) if v]
    phone_card=(has("@permission_row") and any(
        re.search(r"Ram Agro AI Phone Control[^\w]*(?:Off|On)\b",v) for v in vals))
    for l in labels:
        if l=="@settings_root":
            rows=("Advanced Settings","Characters","Add-ons","Default Models","Providers","Plugins","Web Access","Permissions","Workspace","Data Management","Chat Storage","About")
            if has("Settings","General Settings","Models & Services","Data Settings") and (sum(has(v) for v in rows)>=2 or (phone_card and has("Settings"))): return True
        elif l=="@phone_card":
            if phone_card: return True
        elif l=="@phone_disclosure":
            if has("Accessibility permission") and has("Open accessibility settings") and has("Cancel"): return True
        elif l=="@characters":
            if has("Characters") and has("Search characters...","Generical"): return True
        elif l=="@character_home":
            if has("Export") and has("Generical","Configuration","Profile","@prompt_row","Context Management","Models","Capabilities"): return True
        elif l=="@prompt_page":
            if has("Generical") and not has("Export","Search characters...") and (
                has("System Prompt","Intros","Add intro to this character","Available Variables","Reply style")): return True
        elif l=="@reply_style":
            if has("Reply style") and has("@style_anchor"): return True
        elif l=="@style_menu":
            if all(has(t) for t in ("Concise","Detailed","Model default")): return True
        elif l=="@integration":
            if has("Permissions") and not has("Settings") and (phone_card or has("Try It","Digital Assistant")): return True
        elif l=="@app_notices":
            if has("App notifications") and has("Current active Ram Agro AI notifications only (up to 100). Dismissed notifications are not retained here. Other apps are never read.") and has("No active app notifications.","Notifications are turned off in Android. Results may still be available in your chats or scheduled tasks.") and has("Notification settings"): return True
        elif l=="@farmer_home":
            if all(has(v) for v in ("Messages","Ram Agro AI","Weather","App notifications")) and has("Good Morning!","Good Afternoon!","Good Evening!","Good Night!"): return True
        elif l=="@farmer_tools":
            if all(has(v) for v in ("Messages","App notifications","Scan Field / Ask AI","Farm Tools")): return True
        elif l=="@home":
            # Persistent toolbar identity on compact screens where actual farm tiles are offscreen.
            if all(has(v) for v in ("Messages","App notifications","More Options")) and not has("Search chats and messages"): return True
            if has("Temporary Chat","Make Normal Chat","New Message") or (has("Messages") and has("Chat Model")): return True
        elif l=="@drawer":
            if has("Search chats and messages") and all(has(t) for t in ("Weather","Farm Tools")): return True
        elif l=="@farm_sidebar":
            if has("Search chats and messages") and all(has(t) for t in ("Weather","Farm Tools")): return True
        elif l=="@farm_onboarding":
            if has("Ram Agro AI") and has("Choose Your Language","अपनी भाषा चुनें") and has("Skip","छोड़ें","Continue","आगे बढ़ें"): return True
        elif l=="@lite_language":
            if has("Ram Agro AI") and has("Choose your language") and has("English") and has("हिंदी"): return True
        elif l=="@farm_embedded_home":
            if has("Back to chat","चैट पर वापस") and any(v=="All farm tools" or v.startswith(("All farm tools\n","All farm tools, ")) for v in vals) and not has("Choose Your Language","Skip","छोड़ें"): return True
        elif l=="@weather_home":
            if has("Weather & Farm Tools") and has("Weather options") and has("Ram Agro AI Weather","Hourly Forecast","4-Day Forecast","Farm Tools","Next 12 hours","Next 24 hours","Forecast at a glance"): return True
        elif l=="@weather_picker":
            if has("Choose a location") and has("Town or village") and has("Search places") and has("Cancel"): return True
        elif l=="@weather_device_consent":
            if has("Use my location") and has("Use once") and has("Enter a town instead") and any(
                "rounds the coordinates" in v and "Open-Meteo" in v for v in vals): return True
        elif l=="@weather_calendar":
            if has("Crop Calendar") and all(has(t) for t in ("Kharif","Rabi","Zaid")): return True
        elif l=="@chat_options":
            # Clickable Compose rows may merge title and disabled hint in one text node.
            def row(title):
                return any(local(e,p) and any(v==title or v.startswith((title+"\n",title+", ",title+". ",title+" ")) for v in (e.get("text",""),e.get("content-desc",""))) for e in root.iter("node"))
            if has("AI Power") and row("Scheduled tasks") and not row("Live voice"): return True
        elif l=="@ai_power":
            if has("AI Power") and has("Choose speed or deeper reasoning. Available modes depend on your AI model and provider; Max may be slower.","This model does not expose adjustable reasoning power.","Choose a chat model first."): return True
        elif l=="@lite_permissions":
            if has("Continue with selected permissions") and has("Permissions","@permission_row","Notifications","Camera","Approximate location","Read device notifications"): return True
        elif l=="@first_accessibility":
            if has("Continue with selected permissions") and has("@permission_row"): return True
        elif l=="@first_notifications":
            if has("Continue with selected permissions") and has("Notifications"): return True
        elif l=="@first_camera":
            if has("Continue with selected permissions") and has("Camera"): return True
        elif l=="@first_location":
            if has("Continue with selected permissions") and has("Approximate location"): return True
        elif l=="@lite_setup_key":
            if has("Connect NVIDIA NIM") and has("NVIDIA API key") and has("Set up later"): return True
        elif l=="@lite_models":
            if has("Default Models") and has("Automatic · NVIDIA") and has("AI Power"): return True
        elif l=="@lite_media":
            if has("Default Models") and has("Automatic image and video creation") and has("Not allowed"): return True
        elif l=="@lite_provider":
            if has("NVIDIA NIM") and has("Automatic · NVIDIA") and has("Manage key and connection diagnostics"): return True
        elif l=="@background_replies":
            title="Keep replies running when minimized"
            detail="With notifications allowed, keep user-started replies active for up to 10 minutes. No background microphone."
            vals=[v for e in root.iter("node") if local(e,p) for v in (e.get("text",""),e.get("content-desc",""))]
            if any(title in v for v in vals) and any(detail in v for v in vals): return True
        elif has(l): return True
    return False
def signature(root,p):
    # Ignore status bar/battery/clock and unlabeled purely decorative animation.
    return sorted((e.get("text",""),e.get("content-desc",""),e.get("class",""),e.get("bounds",""),e.get("enabled","true"))
                  for e in root.iter("node") if local(e,p) and (e.get("text","") or e.get("content-desc","")))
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
def foreground(text,p,activity=None):
    pattern=r"\b(?:topResumedActivity|mResumedActivity)\s*[:=].*?\b"+re.escape(p)+r"/([\w.$]+)(?=\s|[}])"
    for line in text.splitlines():
        match=re.search(pattern,line)
        if not match: continue
        component=match.group(1)
        if component.startswith("."): component=p+component
        if not activity or component==activity: return True
    return False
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
    farm="com.ramagro.ai.FarmToolsActivity"
    route="me.rerere.rikkahub.RouteActivity"
    assert foreground("topResumedActivity=ActivityRecord{a u0 "+p+"/"+farm+" t9}",p,farm)
    assert not foreground("topResumedActivity=ActivityRecord{a u0 "+p+"/"+farm+"Preview t9}",p,farm)
    assert not foreground("topResumedActivity=ActivityRecord{a u0 "+p+"/"+route+" t9}",p,farm)
    assert not foreground("Hist #0: "+p+"/"+farm,p,farm)
    assert foreground("mResumedActivity: ActivityRecord{a u0 "+p+"/"+route+" t9}",p,route)
    def fixture(*labels):
        tree=ET.Element("hierarchy")
        for i,label in enumerate(labels):
            ET.SubElement(tree,"node",{"text":label,"package":p,"bounds":"[0,"+str(i*50)+"][280,"+str((i+1)*50)+"]"})
        return tree
    root_settings=fixture("Settings","General Settings","Providers","Default Models")
    root_home=fixture("Messages","Chat Model")
    root_drawer=fixture("Search chats and messages","Weather","Farm Tools")
    assert find(root_settings,p,["@settings_root"])
    assert not find(fixture("Settings","Providers"),p,["@settings_root"])
    assert find(fixture("Messages","Ram Agro AI","Good Morning!","Weather","App notifications"),p,["@farmer_home"])
    assert find(fixture("Messages","App notifications","Scan Field / Ask AI","Farm Tools"),p,["@farmer_tools"])
    assert not find(fixture("Messages","App notifications","Farm Tools"),p,["@farmer_tools"])
    assert not find(fixture("Messages","Ram Agro AI","Weather","App notifications"),p,["@farmer_home"])
    assert find(fixture("Messages","App notifications","More Options"),p,["@home"])
    assert not find(root_home,p,["@farmer_home"])
    assert find(root_home,p,["@home"]) and not find(fixture("Messages"),p,["@home"])
    assert find(root_drawer,p,["@drawer"]) and not find(root_drawer,p,["@home"])
    assert find(fixture("Search chats and messages","Weather","Farm Tools"),p,["@farm_sidebar"])
    assert not find(fixture("Search chats and messages","Weather"),p,["@farm_sidebar"])
    assert not find(fixture("Ram Agro AI Weather","Farm Tools"),p,["@farm_sidebar"])
    assert find(fixture("Ram Agro AI","Choose Your Language","Skip"),p,["@farm_onboarding"])
    assert find(fixture("Ram Agro AI","अपनी भाषा चुनें","छोड़ें"),p,["@farm_onboarding"])
    assert not find(fixture("Ram Agro AI","Choose Your Language"),p,["@farm_onboarding"])
    assert find(fixture("Ram Agro AI","Choose your language","English","हिंदी"),p,["@lite_language"])
    assert not find(fixture("Ram Agro AI","Choose your language","English"),p,["@lite_language"])
    assert find(fixture("Back to chat","All farm tools"),p,["@farm_embedded_home"])
    assert not find(fixture("Back to chat","All farm tools","Choose Your Language"),p,["@farm_embedded_home"])
    assert signature(root_settings,p)!=signature(root_home,p)
    assert signature(root_drawer,p)==signature(fixture("Search chats and messages","Weather","Farm Tools"),p)
    assert find(fixture("Weather & Farm Tools","Weather options","Farm Tools"),p,["@weather_home"])
    assert not find(fixture("Ram Agro AI Weather","Hourly Forecast"),p,["@weather_home"])
    assert find(fixture("Use my location","Use once","Enter a town instead",
                "Ram Agro AI rounds the coordinates before sending them to Open-Meteo."),p,["@weather_device_consent"])
    assert not find(fixture("Use my location","Town or village","Search places","Cancel"),p,["@weather_device_consent"])
    assert find(fixture("Choose a location","Search places","Town or village","Cancel"),p,["@weather_picker"])
    assert not find(fixture("Choose a location","Cancel"),p,["@weather_picker"])
    assert find(fixture("Crop Calendar","Kharif","Rabi","Zaid"),p,["@weather_calendar"])
    other=ET.SubElement(root_drawer,"node",{"package":"com.android.systemui","text":"01:01","bounds":"[0,0][100,20]"})
    assert signature(root_drawer,p)==signature(fixture("Search chats and messages","Weather","Farm Tools"),p)
    assert not signature(fixture(),p)
    menu=fixture("AI Power","Scheduled tasks\nSend a message in this normal chat first.")
    assert find(menu,p,["@chat_options"])
    assert not find(fixture("AI Power","Live voice"),p,["@chat_options"])
    assert not find(fixture("AI Power","Scheduled tasks","Live voice"),p,["@chat_options"])
    assert find(fixture("Permissions","Notifications","Continue with selected permissions"),p,["@lite_permissions"])
    assert not find(fixture("Permissions","Notifications"),p,["@lite_permissions"])
    assert find(fixture("Permissions","Accessibility permission","Continue with selected permissions"),p,["@first_accessibility"])
    assert not find(fixture("Accessibility permission"),p,["@first_accessibility"])
    assert find(fixture("Notifications","Continue with selected permissions"),p,["@first_notifications"])
    assert find(fixture("Camera","Continue with selected permissions"),p,["@first_camera"])
    assert find(fixture("Approximate location","Continue with selected permissions"),p,["@first_location"])
    assert not find(fixture("Camera","Permissions"),p,["@first_camera"])
    assert find(fixture("Connect NVIDIA NIM","NVIDIA API key","Set up later"),p,["@lite_setup_key"])
    assert find(fixture("Default Models","Automatic · NVIDIA","AI Power"),p,["@lite_models"])
    assert not find(fixture("Default Models","AI Power","Automatic image and video creation"),p,["@lite_models"])
    assert find(fixture("Default Models","Automatic image and video creation","Not allowed"),p,["@lite_media"])
    assert not find(fixture("Default Models","Automatic image and video creation","Allowed for this NVIDIA account"),p,["@lite_media"])
    assert find(fixture("NVIDIA NIM","Automatic · NVIDIA","Manage key and connection diagnostics"),p,["@lite_provider"])
    assert find(fixture("AI Power","Choose a chat model first."),p,["@ai_power"])
    assert not find(fixture("AI Power"),p,["@ai_power"])
    bg_title="Keep replies running when minimized"
    bg_desc="With notifications allowed, keep user-started replies active for up to 10 minutes. No background microphone."
    assert find(fixture(bg_title,bg_desc),p,["@background_replies"])
    assert find(fixture(bg_title+"\n"+bg_desc),p,["@background_replies"])
    assert not find(fixture(bg_title),p,["@background_replies"])
    card=fixture("Accessibility permission","Ram Agro AI Phone Control · Off")
    assert find(card,p,["@phone_card"])
    assert not find(fixture("Accessibility permission","Not connected"),p,["@phone_card"])
    assert find(fixture("Accessibility permission\nDescription","Ram Agro AI Phone Control · Off"),p,["@phone_card"])
    assert not find(card,p,["@phone_disclosure"])
    assert find(fixture("Accessibility permission","Open accessibility settings","Cancel"),p,["@phone_disclosure"])
    assert find(fixture("Settings","Accessibility permission","Ram Agro AI Phone Control · Off"),p,["@settings_root"])
    assert not find(fixture("Settings","Accessibility permission","Ram Agro AI Phone Control · Off"),p,["@integration"])
    assert find(fixture("Permissions","Accessibility permission","Ram Agro AI Phone Control · Off"),p,["@integration"])
    assert find(fixture("App notifications","Current active Ram Agro AI notifications only (up to 100). Dismissed notifications are not retained here. Other apps are never read.","No active app notifications.","Notification settings"),p,["@app_notices"])
    assert not find(fixture("App notifications"),p,["@app_notices"])
    assert find(fixture("Characters","Generical"),p,["@characters"])
    assert find(fixture("Export","Prompt\nSystem prompts, quick messages, presets"),p,["@character_home"])
    assert find(fixture("Generical","Add intro to this character"),p,["@prompt_page"])
    assert not find(fixture("Export","Generical","System Prompt"),p,["@prompt_page"])
    assert find(fixture("Reply style","Adaptive"),p,["@reply_style"])
    assert not find(fixture("Reply style","Expand"),p,["@reply_style"])
    assert find(fixture("Concise","Detailed","Model default"),p,["@style_menu"])
    assert not find(fixture("Concise","Detailed"),p,["@style_menu"])
    print("UI XML parser fixtures passed (including hotfix pages and negative controls)")
    sys.exit(0)
path=sys.argv[2]
if cmd=="png":
    with open(path,"rb") as f: ok=f.read(8)==bytes([137,80,78,71,13,10,26,10])
    sys.exit(0 if ok else 1)
p=sys.argv[3]
if cmd=="foreground":
    activity=sys.argv[4] if len(sys.argv)>4 and sys.argv[4] else None
    sys.exit(0 if foreground(open(path,encoding="utf-8",errors="replace").read(),p,activity) else 1)
try: root=ET.parse(path).getroot()
except (OSError,ET.ParseError): sys.exit(1)
labels=sys.argv[4:]
if cmd=="same":
    try: other=ET.parse(labels[0]).getroot()
    except (OSError,ET.ParseError,IndexError): sys.exit(1)
    sig=signature(root,p)
    sys.exit(0 if sig and sig==signature(other,p) else 1)
if cmd=="find": sys.exit(0 if find(root,p,labels) else 1)
q=point(root,p,labels,cmd=="scroll")
if q is None: sys.exit(1)
print(*q)
PY
}
if [[ "${1:-}" == --self-test ]]; then ui self-test; python3 "$(dirname "$0")/check-farm-ai-draft.py" --self-test; exit 0; fi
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
mkdir -p -- "$out/pages"
scratch=$(mktemp -d)
printf 'page\timage\taccessibility_tree\n' > "$out/pages.tsv"
printf 'stage\tresult\tdetail\n' > "$out/status.tsv"
record() { printf '%s\t%s\t%s\n' "$1" "$2" "$3" | tee -a "$out/status.tsv"; }
skip() { record "$1" "NOT FOUND" "$2"; }
die() { record "$1" FAIL "$2"; exit 1; }
deadline=$((SECONDS+570))
budget() { (( SECONDS < deadline )); }
remote="/data/local/tmp/lastchat-ui-smoke-$flavor.xml"
started=0
cleanup() {
  local rc=$?
  trap - EXIT
  set +e
  rm -rf -- "$scratch"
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


# Capture XML first: UIAutomator waits for idle whereas screencap does not.
# Keep unproven pixels outside the uploaded evidence; only publish a PNG when
# the expected app labels and foreground match on both sides of the capture.
read_ui() {
  local target="$1"
  budget || return 1
  ad shell rm -f "$remote" >/dev/null || return 1
  ad shell uiautomator dump "$remote" > "$scratch/dump.log" 2>&1 || return 1
  ad exec-out cat "$remote" > "$target" 2>/dev/null || return 1
  [[ -s "$target" ]] || return 1
  ad shell dumpsys activity activities > "$scratch/activities.txt" 2>&1 &&
    ui foreground "$scratch/activities.txt" "$app" "${expected_activity:-}"
}
observe() {
  read_ui "$scratch/current.xml" || return 1
  LAST="$scratch/current.xml"
}
expect() {
  local i
  for i in 1 2 3; do
    if observe && ui find "$LAST" "$app" "$@"; then return 0; fi
    budget || return 1
  done
  return 1
}
show() {
  local name="$1" i; shift
  for i in 1 2 3; do
    budget || return 1
    if read_ui "$scratch/before.xml" && ui find "$scratch/before.xml" "$app" "$@"; then
      sleep 0.35
      ad exec-out screencap -p > "$scratch/frame.png" 2>/dev/null && ui png "$scratch/frame.png" || continue
      if read_ui "$scratch/after.xml" && ui find "$scratch/after.xml" "$app" "$@" &&
        ui same "$scratch/before.xml" "$app" "$scratch/after.xml"; then
        cp -- "$scratch/frame.png" "$out/pages/$name.png" &&
        cp -- "$scratch/after.xml" "$out/pages/$name.xml" || return 1
        LAST="$out/pages/$name.xml"
        printf '%s\tpages/%s.png\tpages/%s.xml\n' "$name" "$name" "$name" >> "$out/pages.tsv"
        record "$name" PASS "Verified foreground, matching named UI trees before/after PNG"
        return 0
      fi
    fi
  done
  return 1
}
tap_here() {
  local l="$1" p x y
  # Exhaustive allow-list of passive navigation. Never allow Connect, Generate,
  # Send, Test, grants, purchases, logins, entering API credentials or external links.
  case "$l" in
    "English"|"Skip intro"|"Permissions"|"Continue with selected permissions"|"Set up later"|"Manage key and connection diagnostics"|"Messages"|"Settings"|"Providers"|"NVIDIA NIM"|"@history_count"|"More Options"|"AI Power"|"Cancel"|"App notifications"|\
    "Advanced Settings"|"Characters"|"Add-ons"|"Default Models"|"Plugins"|"Web Access"|"Permissions"|\
    "Workspace"|"Chat Storage"|"About"|"Statistics"|"Imagine"|"Weather"|"Farm Tools"|"Choose a location"|"Weather options"|"Change location"|"Use my location"|"Enter a town instead"|"Next 12 hours"|"Next 24 hours"|"@permission_row"|"Generical"|"@prompt_row"|"@style_anchor") ;;
    *) return 1;;
  esac
  p=$(ui tap "$LAST" "$app" "$l") || return 1
  read -r x y <<< "$p"
  [[ "$x" =~ ^[0-9]+$ && "$y" =~ ^[0-9]+$ ]] || return 1
  ad shell input tap "$x" "$y" >/dev/null
}
tap_from() { local marker="$1" label="$2"; expect "$marker" && tap_here "$label"; }
back_expect() {
  # Called only after clicking a named, app-owned page entry.
  ad shell dumpsys activity activities > "$scratch/back-activities.txt" 2>&1 &&
    ui foreground "$scratch/back-activities.txt" "$app" || return 1
  ad shell input keyevent KEYCODE_BACK >/dev/null && expect "$@"
}
seek_tap() {
  local section="$1" l="$2" dir p a b c d
  expect "$section" || return 1
  if tap_here "$l"; then return 0; fi
  # Swipe only the one identified app scroll container. Row labels can start
  # above after Back restores a LazyColumn; search both directions, bounded.
  for dir in down down down up up up up; do
    p=$(ui scroll "$LAST" "$app") || return 1
    read -r a b c d <<< "$p"
    if [[ "$dir" == up ]]; then ad shell input swipe "$c" "$d" "$a" "$b" 350 >/dev/null || return 1
    else ad shell input swipe "$a" "$b" "$c" "$d" 350 >/dev/null || return 1; fi
    observe && ui find "$LAST" "$app" "$section" || return 1
    if tap_here "$l"; then return 0; fi
  done
  return 1
}
capture_named_scroll_section() {
  local name="$1" marker="$2" section="${3:-@lite_permissions}" dir p a b c d
  expect "$section" || return 1
  if show "$name" "$marker"; then return 0; fi
  # Keep the permission buttons untouched. Scroll only the permission list
  # and prove the actual named card exists on this same first-launch page.
  for dir in down down down down down up up up up up; do
    p=$(ui scroll "$LAST" "$app") || return 1
    read -r a b c d <<< "$p"
    if [[ "$dir" == up ]]; then ad shell input swipe "$c" "$d" "$a" "$b" 350 >/dev/null || return 1
    else ad shell input swipe "$a" "$b" "$c" "$d" 350 >/dev/null || return 1; fi
    observe && ui find "$LAST" "$app" "$section" || return 1
    if show "$name" "$marker"; then return 0; fi
  done
  return 1
}
capture_background_replies() {
  local i p a b c d
  # Only inspect the actual Advanced Settings LazyColumn. Do not click this
  # switch: doing so may change app policy and request notification permission.
  for i in 0 1 2 3; do
    budget || break
    observe && ui find "$LAST" "$app" "Advanced Settings" || break
    if ui find "$LAST" "$app" @background_replies; then
      if show background-replies @background_replies; then return 0; fi
      break
    fi
    [[ "$i" == 3 ]] && break
    p=$(ui scroll "$LAST" "$app") || break
    read -r a b c d <<< "$p"
    ad shell input swipe "$a" "$b" "$c" "$d" 350 >/dev/null || break
  done
  skip background-replies "The named switch and help text were not both verified; no toggle changed"
}
# Capture passive proof. Never tap 'Open accessibility settings', grant service access,
# change a style, send a message, add a key, or contact an inference endpoint.
capture_phone_permission() {
  local page="$1"
  if ! expect "$page" || ! ui find "$LAST" "$app" @phone_card; then
    skip phone-control-permission "Card not identifiable on this page; no permission requested"
    return 0
  fi
  show phone-control-permission @phone_card || { skip phone-control-permission "Named card did not settle"; return 0; }
  if tap_here @permission_row; then
    if expect @phone_disclosure; then
      show phone-control-disclosure @phone_disclosure || skip phone-control-disclosure "Disclosure verified but not stable for capture"
      back_expect "$page" || die permission-return "Could not dismiss disclosure without leaving approved app UI"
    elif expect "$page"; then skip phone-control-disclosure "Tap did not open the named disclosure"
    else die permission-route "Unexpected destination; no system settings or permissions touched"; fi
  else skip phone-control-disclosure "Permission card not uniquely clickable"; fi
}
capture_reply_style() {
  local i p a b c d
  if ! tap_from @characters "Generical"; then skip reply-style "Default character is not uniquely actionable"; return 0; fi
  if ! expect @character_home; then
    expect @characters && { skip reply-style "Default profile did not open"; return 0; }
    die style-route "Cannot identify the opened profile"
  fi
  if seek_tap @character_home @prompt_row; then
    if expect @prompt_page; then
      for i in 0 1 2 3 4 5; do
        if ui find "$LAST" "$app" @reply_style; then break; fi
        [[ "$i" == 5 ]] && break
        p=$(ui scroll "$LAST" "$app") || break
        read -r a b c d <<< "$p"
        ad shell input swipe "$a" "$b" "$c" "$d" 350 >/dev/null || break
        observe && ui find "$LAST" "$app" "Generical" || break
      done
      if ui find "$LAST" "$app" @reply_style && show reply-style @reply_style; then
        if tap_here @style_anchor; then
          if expect @style_menu; then
            show reply-style-options @style_menu || skip reply-style-options "Open style menu did not settle"
            back_expect @reply_style || die style-options-return "Did not return from dropdown; no option selected"
          elif expect @reply_style; then skip reply-style-options "Style menu did not open"
          else die style-options-route "Unrecognized style dropdown tree"; fi
        else skip reply-style-options "Default selector not uniquely clickable"; fi
      else skip reply-style "Did not verify both the style label and default; no style changed"; fi
      back_expect @character_home || die style-prompt-return "Could not return to character editor"
    elif expect @character_home; then skip reply-style "Prompt page did not open"
    else die style-prompt-route "Unrecognized page after opening Prompt"; fi
  else skip reply-style "Prompt row not safely actionable"; fi
  back_expect @characters || die style-character-return "Could not return to Characters"
}
settings_page() {
  local name="$1" row="$2"; shift 2
  if ! seek_tap @settings_root "$row"; then
    skip "$name" "Named row absent, ambiguous or not safely actionable"
    return 0
  fi
  if show "$name" "$@"; then
    if [[ "$name" == advanced-settings ]]; then capture_background_replies; fi
    if [[ "$name" == characters ]]; then capture_reply_style; fi
    if [[ "$name" == android-integration && ! -s "$out/pages/phone-control-permission.png" ]]; then
      capture_phone_permission @integration
    fi
    back_expect @settings_root || die "$name-return" "Settings did not return after Back"
  elif expect @settings_root; then
    skip "$name" "Tap did not leave Settings"
  else
    skip "$name" "Destination markers or matching screenshot unavailable"
    back_expect @settings_root || die "$name-return" "Could not safely return to Settings"
  fi
}
providers() {
  seek_tap @settings_root "Providers" && show providers @lite_provider ||
    die providers "NVIDIA-only provider route was not verified"
  tap_here "Manage key and connection diagnostics" && show nvidia-detail "Configuration" "NVIDIA model history" ||
    die nvidia-detail "NVIDIA detail did not open"
  seek_tap "NVIDIA NIM" "@history_count" &&
    show model-history "No model attempts recorded yet." "Clear history" ||
      die model-history "Model history must open even without an API key"
  tap_here "Cancel" || back_expect "Configuration" || die model-history-return "History dialog did not close"
  back_expect @lite_provider || die provider-return "Could not return to NVIDIA-only provider route"
  back_expect @settings_root || die providers-return "Settings did not return"
}

# The source cold-start screenshot may precede onboarding. Name it from the
# observed page instead of reporting a home picture as an onboarding picture.
expect @lite_language @lite_permissions || die cold-start "No foreground setup language or permission UI"
if ui find "$LAST" "$app" @lite_language; then
  show onboarding @lite_language || die onboarding "No stable unified language capture"
  tap_here "English" || die onboarding-language "English choice not uniquely actionable"
fi
if expect @lite_permissions; then
  show first-launch-permissions @lite_permissions || die onboarding-permissions "First-launch review unavailable"
  capture_named_scroll_section setup-accessibility @first_accessibility ||
    die setup-accessibility "First-launch Accessibility option missing"
  capture_named_scroll_section setup-notifications @first_notifications ||
    die setup-notifications "First-launch notifications option missing"
  capture_named_scroll_section setup-camera @first_camera ||
    die setup-camera "First-launch camera option missing"
  capture_named_scroll_section setup-location @first_location ||
    die setup-location "First-launch approximate location option missing"
  tap_here "Continue with selected permissions" && show first-launch-nvidia @lite_setup_key ||
    die onboarding-nvidia "NVIDIA direct-save screen missing"
  tap_here "Set up later" || die onboarding-later "Could not continue without API key"
else
  die onboarding-permissions "Fresh install must expose optional Android permission review before model setup"
fi
show home-chat @farmer_home || die home-chat "Combined branded farming greeting and weather were not verified"
capture_named_scroll_section home-scanner-tools @farmer_tools @home || die home-scanner-tools "Real scanner and farm tools must both appear after scrolling on this same Home"
# Restore Home's actual top without opening or transmitting anything.
for home_up in 1 2 3 4 5; do
  if expect @farmer_home; then break; fi
  expect @home || die home-scroll "Lost Home while restoring top"
  home_point=$(ui scroll "$LAST" "$app") || die home-scroll "Home not scrollable"
  read -r home_a home_b home_c home_d <<< "$home_point"
  ad shell input swipe "$home_c" "$home_d" "$home_a" "$home_b" 350 >/dev/null || die home-scroll "Cannot scroll back to greeting"
done
expect @farmer_home || die home-scroll "Top greeting/Weather not restored"
tap_from @home "App notifications" && show app-notifications @app_notices || die app-notifications "Home must expose active app-owned alerts without reading device messages"
back_expect @home || die app-notifications-return "Could not return from app alerts"
# New chats expose the overflow as well. Record the actual menu now so a later
# optional settings page cannot consume the entire evidence budget.
tap_from @home "More Options" && show chat-options @chat_options ||
  die chat-options "Fresh chat must expose the menu, AI Power and schedule without voice"
record schedule "NOT OPENED" "Visible entry; no chat sent or task queued"
record live-voice PASS "Removed voice entry not present"
tap_here "AI Power" && show ai-power @ai_power ||
  die ai-power "AI Power must open its explanatory sheet on the fresh installation"
back_expect @home || die ai-power-return "Could not return to fresh chat"
tap_from @home "Messages" && show conversation-drawer @drawer || die conversation-drawer "Verified drawer required"
tap_here "Settings" && show settings @settings_root || die settings "Release must expose its drawer Settings button"
capture_phone_permission @settings_root
# The root LazyColumn is traversed in source order (SettingPage.kt). Only inspect
# the named entry pages; never touch their configuration switches, external links,
# backup/import/export buttons, device permissions, server or generation buttons.
settings_page advanced-settings "Advanced Settings" "Theme Settings" "Color Mode" "UI Customization"
seek_tap @settings_root "Default Models" && show automatic-models @lite_models ||
  die automatic-models "Single Automatic NVIDIA route and global power not verified"
capture_named_scroll_section automatic-media @lite_media "Default Models" ||
  die automatic-media "Separate consent-off media card missing after scrolling the same Default Models page"
back_expect @settings_root || die automatic-models-return "Could not return to Settings"
providers
settings_page android-integration "Permissions" @integration
settings_page chat-storage "Chat Storage" "App storage" "Memory embeddings"
settings_page about "About" "Source Code" "Architecture" "Device"
back_expect @home @drawer || die settings-return "Cannot safely return to the original chat or drawer"

# The module-only navigation test cannot prove that LastChat actually exposes
# Farm Tools in the original drawer. Enter it from the real host, never from
# an explicit ADB Activity launch. First-run capture must stop before any
# Skip/Continue/location action; Back must return to LastChat's own Activity.
farm_host_entry() {
  local expected_activity="me.rerere.rikkahub.RouteActivity"
  if ! ui find "$LAST" "$app" @drawer; then
    tap_from @home "Messages" && expect @drawer ||
      die farm-host-sidebar "Could not open the original LastChat drawer"
  fi
  show farm-tools-sidebar @farm_sidebar ||
    die farm-host-sidebar "Weather and Farm Tools were not both verified in the original drawer"
  tap_here "Farm Tools" || die farm-host-tap "Farm Tools drawer row was not uniquely actionable"
  expected_activity="com.ramagro.ai.FarmToolsActivity"
  show farm-tools-entry @farm_embedded_home ||
    die farm-host-entry "Drawer did not foreground the already-configured native Farm home"
  # Capture named screens and exact component names, without duplicate setup.
  ad shell dumpsys activity activities > "$out/farm-entry-activities.txt" 2>&1 &&
    ui foreground "$out/farm-entry-activities.txt" "$app" "$expected_activity" ||
    die farm-host-entry "Native Farm Tools component not resumed"
  ad shell input keyevent KEYCODE_BACK >/dev/null || die farm-host-return "Hardware Back failed"
  expected_activity="me.rerere.rikkahub.RouteActivity"
  show farm-tools-return @home @drawer ||
    die farm-host-return "Back did not return to original LastChat Activity"
  record farm-host-route PASS "Original drawer opened embedded FarmToolsActivity directly, no duplicate onboarding; Back resumed RouteActivity; no permission/location action"
}
if [[ "$flavor" == stable ]]; then farm_host_entry; fi

for row in "Weather"; do
  if ! ui find "$LAST" "$app" @drawer; then
    if ! tap_from @home "Messages" || ! expect @drawer; then die "$row" "Drawer unavailable"; fi
  fi
  if ! tap_here "$row"; then die "$row" "Drawer entry not uniquely actionable"; fi
  if [[ "$row" == Weather ]]; then
    # First launch attempts an opted-in area in the foreground. A real saved area
    # or an actionable no-fix fallback is acceptable on this no-GPS emulator.
    # Never expect a modal to reappear without a user tap.
    show weather-home-initial @weather_home || die weather-home-initial "First visit did not show the forecast dashboard"
    if ui find "$LAST" "$app" @weather_picker; then
      die weather-auto-modal "Weather opened a location dialog without a location-action tap"
    fi
    if ui find "$LAST" "$app" "Choose a location"; then
      ui find "$LAST" "$app" "Choose a town or village for a local forecast." ||
        die weather-no-fix "Unresolved weather location has no visible fallback hint"
      tap_here "Choose a location" && show weather-location @weather_picker ||
        die weather-picker "Explicit fallback button did not open the location choices"
      record weather-first-visit PASS "No automatic fix available on emulator; explicit location fallback opened on tap, never a repeated modal"
    else
      tap_here "Weather options" && expect "Remove saved location" ||
        die weather-saved-area "Weather displayed no choose action, but a real saved-area state could not be verified"
      tap_here "Change location" && show weather-location @weather_picker ||
        die weather-picker "Saved-location change action did not open the location choices"
      record weather-first-visit PASS "Verified accessible saved-area removal control; location picker opened only through explicit Change location"
    fi
    # The location picker discloses the public approximate area up front; the
    # explicit Use my location tap now starts acquisition without a second
    # confirmation. This disposable UI sweep must not send location to a live
    # provider; fake-location Compose regressions exercise the actual tap.
    ui find "$LAST" "$app" "Approximate area only, sent to Open-Meteo for weather. No movement tracking." ||
      die weather-device-consent "Single-step approximate location disclosure was not visible"
    ui tap "$LAST" "$app" "Use my location" >/dev/null ||
      die weather-device-action "Explicit location action was not uniquely actionable"
    show weather-device-consent @weather_picker || die weather-device-consent "Could not capture the disclosed one-step location picker"
    record weather-device-action PASS "Disclosed and uniquely actionable location button; no real location request from smoke test"
    tap_here Cancel && show weather-home @weather_home || die weather-picker-back "Could not return to native forecast without a location request"
    seek_tap @weather_home "Next 12 hours" && expect "Next 24 hours" && tap_here "Next 24 hours" &&
      show weather-hour-range "Next 24 hours" || die weather-range "12/24 hour selector did not change"
  fi
  back_expect @home @drawer || die drawer-page-return "Could not return after a passive drawer page"
done
if ui find "$LAST" "$app" @drawer; then back_expect @home || die drawer-return "Drawer did not close"; fi


# On this disposable emulator only, exercise an actually typed local command after the
# passive screen sweep. No API key, network provider, Accessibility service or Gmail send.
if [[ "$flavor" == stable ]]; then
  python3 tools/ci/check-direct-app-open.py "$serial" "$app" "$out/direct-open" ||
    die direct-app-open "Foreground typed command did not launch or return its local receipt"
  record direct-app-open PASS "Real composer opened Android Settings; Back returned to the local receipt"
  # Last test: allow the unsent draft to remain open for evidence; never send it or configure a model.
  python3 tools/ci/check-farm-ai-draft.py "$serial" "$app" "$out/farm-ai-draft" ||
    die farm-ai-draft "Host Farm review did not produce the real editable unsent chat draft"
  record farm-ai-draft PASS "Farm reviewed exact question and opened the existing main Ram Agro AI editable unsent chat composer directly; no character chooser"
fi
