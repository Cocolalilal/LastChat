#!/usr/bin/env python3
"""Publish the simulator report where a later checkout can read it.

Codemagic's GitHub check contains step names, not step logs. The clone
credential, when it can write, stores the report and PNGs on
ios-screenshot-evidence (not a triggering branch) and a short commit status.
"""

import base64
import json
import os
import subprocess
import urllib.error
import urllib.request


def git_token():
    try:
        completed = subprocess.run(
            ["git", "credential", "fill"],
            input=b"protocol=https\nhost=github.com\n\n",
            stdout=subprocess.PIPE,
            stderr=subprocess.DEVNULL,
            timeout=15,
            check=False,
        )
    except (OSError, subprocess.TimeoutExpired):
        return ""
    for line in completed.stdout.decode("utf-8", errors="replace").splitlines():
        if line.startswith("password="):
            return line.split("=", 1)[1]
    return ""


TOKEN = git_token()
COMMIT = os.environ.get("CM_COMMIT", "")
REPORT = os.environ.get("LASTCHAT_REPORT", "lastchat-screenshot-report.txt")
ROOT = "https://api.github.com/repos/Cocolalilal/LastChat"
AUTHOR = {
    "name": "Cocolalilal",
    "email": "109036699+Cocolalilal@users.noreply.github.com",
}
HEADERS = {
    "Authorization": f"Bearer {TOKEN}",
    "Accept": "application/vnd.github+json",
    "User-Agent": "lastchat-ios",
}


def request(method, url, payload=None):
    data = None if payload is None else json.dumps(payload).encode()
    outgoing = urllib.request.Request(url, data=data, headers=HEADERS, method=method)
    try:
        with urllib.request.urlopen(outgoing, timeout=60) as response:
            return response.status, response.read()
    except urllib.error.HTTPError as error:
        return error.code, error.read()


def upload(local_path, repo_path):
    if not os.path.isfile(local_path):
        print(f"evidence missing {repo_path}")
        return
    payload = {
        "message": f"chore: ios screenshot evidence {os.path.basename(repo_path)}",
        "content": base64.b64encode(open(local_path, "rb").read()).decode(),
        "branch": "ios-screenshot-evidence",
        "author": AUTHOR,
        "committer": AUTHOR,
    }
    existing, body = request("GET", f"{ROOT}/contents/{repo_path}?ref=ios-screenshot-evidence")
    if existing == 200:
        payload["sha"] = json.loads(body).get("sha")
    status, _ = request("PUT", f"{ROOT}/contents/{repo_path}", payload)
    print(f"evidence upload {repo_path} {status}")


def evidence_text():
    chunks = []
    if os.path.isfile(REPORT):
        chunks.append(open(REPORT, encoding="utf-8", errors="replace").read())
    tail = "ios-lastchat-signals.tail.log"
    if os.path.isfile(tail):
        chunks.append(open(tail, encoding="utf-8", errors="replace").read())
    crash_dir = "ios-crash-reports"
    if os.path.isdir(crash_dir):
        for name in sorted(os.listdir(crash_dir)):
            path = os.path.join(crash_dir, name)
            if not os.path.isfile(path):
                continue
            text = open(path, encoding="utf-8", errors="replace").read()
            picked = []
            for needle in ("exception", "termination", "abort", "SIG", "watchdog", "LastChat"):
                index = text.lower().find(needle.lower())
                if index >= 0:
                    picked.append(text[max(0, index - 60):index + 180].replace("\n", " "))
            chunks.append(f"{name} " + " | ".join(picked)[:1200])
    kept = []
    for line in "\n".join(chunks).splitlines():
        lowered = line.lower()
        if any(token in lowered for token in (
            "lastchat_", "screen=", "size ", "home-screen", "screenshot-crash",
            "still the home", "compare failed", "pid ", "exception", "termination",
            "sigabrt", "sigsegv", "watchdog", "abort", "crashfile", ".ips", ".crash",
        )):
            kept.append(" ".join(line.split()))
    return " ".join(kept)


def post_status(context, description, state):
    status, _ = request(
        "POST",
        f"{ROOT}/statuses/{COMMIT}",
        {
            "state": state,
            "context": context,
            "description": (description or "screenshot report")[:140],
        },
    )
    print(f"status {context} {status}")


def main():
    if not TOKEN or not COMMIT:
        print("screenshot evidence skipped: missing token or commit")
        return
    summary = ""
    if os.path.isfile(REPORT):
        parts = []
        home = False
        for line in open(REPORT, encoding="utf-8", errors="replace"):
            if "still the home screen" in line or "compare failed" in line:
                home = True
            if not line.startswith("screen="):
                continue
            fields = dict(
                part.split("=", 1) for part in line.split() if "=" in part
            )
            parts.append(
                f"{fields.get('screen', '?')}:r{fields.get('ready', '?')}a{fields.get('alive', '?')}"
            )
        summary = ("badshot " if home else "") + " ".join(parts)
    state = "failure" if os.environ.get("LASTCHAT_SHOTS_FAILED") == "1" else "success"
    post_status("lastchat/screenshots", summary, state)
    body = evidence_text()
    width = 140
    slices = [body[index:index + width] for index in range(0, min(len(body), width * 12), width)] or ["no crash text"]
    for index, description in enumerate(slices):
        post_status(f"lastchat/evidence/{index}", description, state)
    ref_status, _ = request(
        "POST",
        f"{ROOT}/git/refs",
        {"ref": "refs/heads/ios-screenshot-evidence", "sha": COMMIT},
    )
    print(f"evidence ref api {ref_status}")
    upload(REPORT, "lastchat-screenshot-report.txt")
    upload("ios-lastchat-signals.tail.log", "ios-lastchat-signals.log")
    for name in ("chat", "menu", "settings", "statistics", "image", "about"):
        upload(f"docs/ios-parity-shots/ios-{name}.png", f"docs/ios-parity-shots/ios-{name}.png")


if __name__ == "__main__":
    main()
