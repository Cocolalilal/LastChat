"""Tap the actual typed-chat entry point, on the project's disposable API 35 CI emulator only."""
import os
import pathlib
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

APP = "lastchat.rikkafork.cocolal"
SETTINGS = "com.android.settings"
PROMPT = "open android settings"
RECEIPT = "Opening Android Settings on your phone."
SERIAL, package, dest = sys.argv[1:]
if not (os.getenv("GITHUB_ACTIONS") == "true" and os.getenv("RUNNER_OS") == "Linux"
        and re.fullmatch(r"emulator-[0-9]+", SERIAL) and package == APP):
    raise SystemExit("Refusing to operate outside the stable disposable GitHub CI emulator")
out = pathlib.Path(dest)
out.mkdir(parents=True, exist_ok=True)

def adb(*args, binary=False):
    data = subprocess.check_output(["adb", "-s", SERIAL, *args], timeout=22)
    return data if binary else data.decode("utf-8", "replace").strip()

def top(pkg):
    text = adb("shell", "dumpsys", "activity", "activities")
    return any(re.search(r"\b(?:topResumedActivity|mResumedActivity)\s*[:=].*?\b" +
                         re.escape(pkg) + r"/[\w.$]+", l) for l in text.splitlines())

def tree():
    if not top(APP):
        return None
    path = "/data/local/tmp/lastchat-direct-command.xml"
    adb("shell", "rm", "-f", path)
    adb("shell", "uiautomator", "dump", path)
    data = adb("exec-out", "cat", path, binary=True)
    if not top(APP):
        return None
    return ET.fromstring(data)

def wait(fn, label, limit=36):
    deadline = time.monotonic() + limit
    while time.monotonic() < deadline:
        result = fn()
        if result is not None and result is not False:
            return result
        time.sleep(0.5)
    raise RuntimeError(label)

def center(e):
    m = re.fullmatch(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", e.get("bounds", ""))
    if m:
        x, y, X, Y = map(int, m.groups())
        if X > x and Y > y:
            return ((x + X) // 2, (y + Y) // 2)
    return None

def local_nodes(root):
    return [] if root is None else [
        n for n in root.iter("node") if n.get("package") == APP and n.get("enabled", "true") == "true"
        and n.get("visible-to-user", "true") == "true" and center(n)]

def editor(root):
    candidates = [n for n in local_nodes(root) if n.get("class") == "android.widget.EditText"
                  and not n.get("text") and n.get("password") != "true"]
    return center(candidates[0]) if len(candidates) == 1 else False

def send_point(root, prompt):
    nodes = local_nodes(root)
    if not any(n.get("class") == "android.widget.EditText" and n.get("text") == prompt for n in nodes):
        return False
    parents = {c: p for p in root.iter() for c in p}
    points = set()
    for n in nodes:
        if n.get("content-desc") != "Send" and n.get("text") != "Send":
            continue
        anchor = n
        while anchor is not None and (anchor.get("package") != APP or anchor.get("clickable") != "true"):
            anchor = parents.get(anchor)
        if anchor is not None and anchor.get("enabled", "true") == "true":
            points.add(center(n))
    return next(iter(points)) if len(points) == 1 else False

def type_and_send(prompt):
    if prompt not in [PROMPT, "youtub open karo"]:
        raise RuntimeError("Only two hardcoded non-communicating test inputs are allowed")
    x, y = wait(lambda: editor(tree()), "Cannot find the real empty LastChat composer")
    adb("shell", "input", "tap", str(x), str(y))
    adb("shell", "input", "text", prompt.replace(" ", "%s"))
    x, y = wait(lambda: send_point(tree(), prompt), "Typed prompt or enabled accessible Send was not verified")
    if not top(APP):
        raise RuntimeError("Composer is no longer foreground")
    adb("shell", "input", "tap", str(x), str(y))

def has_receipt(root, prompt, receipt):
    values = [n.get("text", "") for n in local_nodes(root)]
    return root if any(prompt in v for v in values) and any(receipt in v for v in values) else False

def capture_chat(prompt, receipt, name):
    root = wait(lambda: has_receipt(tree(), prompt, receipt), "Command and local receipt did not appear")
    (out / (name + ".xml")).write_bytes(ET.tostring(root, encoding="utf-8"))
    image = adb("exec-out", "screencap", "-p", binary=True)
    if not image.startswith(b"\x89PNG\r\n\x1a\n") or not top(APP):
        raise RuntimeError("Chat screenshot did not match LastChat foreground")
    (out / (name + ".png")).write_bytes(image)

if adb("shell", "getprop", "ro.kernel.qemu") != "1" or adb("shell", "getprop", "ro.build.version.sdk") != "35":
    raise SystemExit("Expected the known API 35 emulator")
# Always installed on a stock emulator, non-communicating, needs no permissions to view.
type_and_send(PROMPT)
wait(lambda: top(SETTINGS), "Chat returned text but did not actually open Android Settings")
(out / "foreground-settings.txt").write_text("The resumed package after typed Send was com.android.settings.\n")
adb("shell", "input", "keyevent", "KEYCODE_BACK")
wait(lambda: top(APP), "Back did not return from Settings to LastChat")
capture_chat(PROMPT, RECEIPT, "accepted-command")
print("PASS: foreground typed app opening, Android Settings actually resumed, Back, local receipt")
# Google service apps aren't required for CI. When YouTube is missing, exercise the exact
# screenshot typo: the website is offered, never auto-opened or visited.
if not adb("shell", "pm", "list", "packages", "com.google.android.youtube").splitlines().count("package:com.google.android.youtube"):
    type_and_send("youtub open karo")
    capture_chat("youtub open karo", "The YouTube app isn’t available", "youtube-unavailable")
    print("PASS: exact missing-YouTube typo path stayed local, with an honest web fallback")
else:
    print("SKIP: YouTube is installed; real networked apps aren't opened during CI")
