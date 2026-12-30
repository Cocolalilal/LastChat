"""Actual stable host Farm->reviewed AI draft smoke, never invokes model Send or permission prompts."""
import os
import pathlib
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

APP = "lastchat.rikkafork.cocolal"
ROUTE = "me.rerere.rikkahub.RouteActivity"
FARM = "com.ramagro.ai.FarmToolsActivity"
QUESTION = "FarmDraftSmoke1414"
EXACT = "Farm question: " + QUESTION
# Exhaustive, non-communicating navigation only. No Send, login, provider, permission, URL, or Generate taps.
ALLOWED = {
    "Messages", "Farm Tools", "English", "Skip", "छोड़ें", "All farm tools", "सभी औज़ार",
    "Ask in LastChat", "LastChat में पूछें", "Review exact text", "पूरा पाठ देखें",
    "Open chat draft", "चैट ड्राफ्ट खोलें", "Generical", "Default Character",
}

def bounds(node):
    m = re.fullmatch(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.get("bounds", ""))
    if not m:
        return None
    x, y, X, Y = map(int, m.groups())
    return (x, y, X, Y) if X-x >= 4 and Y-y >= 4 and X <= 10000 and Y <= 10000 else None


def local(node):
    return node.get("package") == APP and node.get("visible-to-user", "true") != "false" and bounds(node) is not None


def values(node):
    return (node.get("text", ""), node.get("content-desc", ""))


def contains(root, label):
    return any(label in value for n in root.iter("node") if local(n) for value in values(n))


def matches(node, labels):
    # Clickable Compose container may merge its title and subtitle; only match exact title/prefix delimiter.
    return any(v == l or v.startswith((l + "\n", l + ", ")) for v in values(node) for l in labels)


def target(root, labels):
    if not set(labels) <= ALLOWED:
        raise ValueError("Disallowed navigation label")
    parents = {child: parent for parent in root.iter() for child in parent}
    positions = set()
    for n in root.iter("node"):
        if not local(n) or not matches(n, labels):
            continue
        chain = []
        x = n
        while x is not None:
            chain.append(x)
            x = parents.get(x)
        if any(x.get("enabled", "true") == "false" or x.get("visible-to-user", "true") == "false" for x in chain):
            continue
        anchor = next((x for x in chain if local(x) and x.get("clickable") == "true"), None)
        if anchor is None:
            continue
        a,b,A,B = bounds(anchor)
        x,y,X,Y = bounds(n)
        x,y,X,Y = max(x,a),max(y,b),min(X,A),min(Y,B)
        if X-x >= 4 and Y-y >= 4:
            positions.add(((x+X)//2,(y+Y)//2))
    return next(iter(positions)) if len(positions) == 1 else None


def edit_node(root):
    nodes = [n for n in root.iter("node") if local(n) and n.get("class") == "android.widget.EditText"
             and n.get("enabled", "true") != "false" and n.get("password") != "true"]
    return nodes[0] if len(nodes) == 1 else None


def has_question(root):
    field = edit_node(root)
    return field is not None and field.get("text", "") == QUESTION


def draft_in_composer(root):
    # A genuine unsent editable composer, not a chat bubble or assistant answer.
    field = edit_node(root)
    if field is None or EXACT not in field.get("text", ""):
        return False
    if any(QUESTION in v for n in root.iter("node") if n is not field and local(n)
           and n.get("class") != "android.widget.EditText" for v in values(n)):
        return False
    return True


def self_test():
    xml = f'''<hierarchy><node package="{APP}" bounds="[0,0][320,640]">
       <node package="{APP}" bounds="[10,100][300,160]" clickable="true"><node package="{APP}" text="Ask in LastChat, Review selected local context and prepare a draft" bounds="[20,105][295,155]"/></node>
       <node package="{APP}" text="Review exact text" bounds="[50,300][280,350]" clickable="true" enabled="true"/>
       <node package="{APP}" text="Send" bounds="[230,500][310,560]" clickable="true"/>
       <node package="{APP}" class="android.widget.EditText" text="{EXACT}" bounds="[12,400][300,500]"/>
       <node package="com.android.systemui" text="{QUESTION}" bounds="[0,0][100,30]"/>
       </node></hierarchy>'''
    root = ET.fromstring(xml)
    assert target(root, ("Ask in LastChat",)) == (157,130)
    assert target(root, ("Review exact text",)) == (165,325)
    assert draft_in_composer(root)
    try:
        target(root, ("Send",))
        raise AssertionError("Send not rejected")
    except ValueError:
        pass
    ET.SubElement(root, "node", {"package":APP,"bounds":"[10,30][300,60]","class":"android.widget.TextView","text":EXACT})
    assert not draft_in_composer(root)
    field = edit_node(root); field.set("text", QUESTION)
    assert has_question(root) and not draft_in_composer(root)
    print("Farm AI host UI parser fixtures passed: exact click, editable draft, sent-bubble rejection, Send prohibition")


if sys.argv[1:] == ["--self-test"]:
    self_test()
    raise SystemExit(0)

serial, package, destination = sys.argv[1:]
if not (os.getenv("GITHUB_ACTIONS") == "true" and os.getenv("RUNNER_OS") == "Linux" and
        package == APP and re.fullmatch(r"emulator-[0-9]+", serial)):
    raise SystemExit("Requires the isolated stable GitHub Android emulator")
out = pathlib.Path(destination); out.mkdir(parents=True, exist_ok=True)
remote = "/data/local/tmp/lastchat-farm-ai-draft.xml"

def adb(*args, binary=False):
    data = subprocess.check_output(["adb", "-s", serial, *args], timeout=22)
    return data if binary else data.decode("utf-8", "replace").strip()


def top(activity):
    text = adb("shell", "dumpsys", "activity", "activities")
    for line in text.splitlines():
        m = re.search(r"\b(?:topResumedActivity|mResumedActivity)\s*[:=].*?\b" + re.escape(APP) + r"/([\w.$]+)(?=\s|[}])", line)
        if m:
            component = m.group(1)
            if component.startswith("."):
                component = APP + component
            if component == activity:
                return True
    return False


def tree(activity):
    if not top(activity):
        return None
    adb("shell", "rm", "-f", remote)
    adb("shell", "uiautomator", "dump", remote)
    data = adb("exec-out", "cat", remote, binary=True)
    if not top(activity):
        return None
    try:
        return ET.fromstring(data)
    except ET.ParseError:
        return None


def wait(activity, predicate, error, limit=35):
    deadline = time.monotonic() + limit
    while time.monotonic() < deadline:
        try:
            r = tree(activity)
            if r is not None and predicate(r):
                return r
        except (subprocess.CalledProcessError, subprocess.TimeoutExpired, ET.ParseError):
            pass
        time.sleep(.5)
    raise RuntimeError(error)


def click(activity, labels, predicate=lambda r: True):
    r = wait(activity, lambda r: predicate(r) and target(r, labels) is not None, "Could not identify local control: " + "/".join(labels))
    x,y = target(r,labels)
    if not top(activity):
        raise RuntimeError("Activity changed before local navigation")
    adb("shell", "input", "tap", str(x), str(y))


def stable_signature(root):
    return sorted((n.get("class",""),*values(n),n.get("bounds","")) for n in root.iter("node") if local(n) and any(values(n)))


def capture(activity, predicate, name):
    for _ in range(3):
        before = wait(activity,predicate,"Missing expected screen for " + name)
        time.sleep(.45)
        png = adb("exec-out", "screencap", "-p", binary=True)
        after = tree(activity)
        if after is not None and predicate(after) and stable_signature(before) == stable_signature(after) and png.startswith(b"\x89PNG\r\n\x1a\n"):
            (out / (name + ".png")).write_bytes(png)
            (out / (name + ".xml")).write_bytes(ET.tostring(after,encoding="utf-8"))
            return
    raise RuntimeError("Unstable actual screenshot: " + name)


if adb("shell","getprop","ro.kernel.qemu") != "1" or adb("shell","getprop","ro.build.version.sdk") != "35":
    raise SystemExit("Expected API35 hardware emulator")
try:
    click(ROUTE,("Messages",))
    click(ROUTE,("Farm Tools",),lambda r: contains(r,"Weather") and contains(r,"Search chats and messages"))
    # Earlier passive smoke backed out of onboarding without configuring anything.
    # Here choose English and skip setup; never click GPS, Continue or any permission action.
    click(FARM,("English",),lambda r: contains(r,"Choose Your Language") or contains(r,"अपनी भाषा चुनें"))
    click(FARM,("Skip","छोड़ें"),lambda r: contains(r,"Choose Your Language") or contains(r,"अपनी भाषा चुनें"))
    click(FARM,("All farm tools","सभी औज़ार"))
    click(FARM,("Ask in LastChat","LastChat में पूछें"),lambda r: contains(r,"Find a tool") or contains(r,"औज़ार खोजें"))
    r = wait(FARM,lambda r: edit_node(r) is not None and (contains(r,"Farm question") or contains(r,"खेती का सवाल")),"Farm question editor missing")
    x,y,X,Y=bounds(edit_node(r)); adb("shell","input","tap",str((x+X)//2),str((y+Y)//2))
    adb("shell","input","text",QUESTION)
    wait(FARM,has_question,"Exact local question not entered")
    keyboard = adb("shell","dumpsys","input_method")
    if re.search(r"\b(?:mInputShown|mIsInputViewShown)=true\b",keyboard):
        adb("shell","input","keyevent","KEYCODE_BACK")
    click(FARM,("Review exact text","पूरा पाठ देखें"),has_question)
    preview=lambda r: contains(r,EXACT) and (contains(r,"Destination:") or contains(r,"गंतव्य:")) and target(r,("Open chat draft","चैट ड्राफ्ट खोलें")) is not None
    capture(FARM,preview,"01-exact-reviewed-text")
    click(FARM,("Open chat draft","चैट ड्राफ्ट खोलें"),preview)
    chooser=lambda r: contains(r,"Share with character") and contains(r,EXACT)
    capture(ROUTE,chooser,"02-host-assistant-chooser")
    click(ROUTE,("Generical","Default Character"),chooser)
    capture(ROUTE,draft_in_composer,"03-unsent-editable-composer")
    (out/"result.txt").write_text("PASS: Real host Farm AI question reviewed exactly, opened existing assistant chooser, became editable unsent LastChat draft. No Send, provider setup, API key, GPS permission or remote request was performed.\n",encoding="utf-8")
    print((out/"result.txt").read_text())
finally:
    adb("shell","rm","-f",remote)
