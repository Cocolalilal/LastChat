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


def main():
    if not TOKEN or not COMMIT:
        print("screenshot evidence skipped: missing token or commit")
        return
    summary = ""
    if os.path.isfile(REPORT):
        parts = []
        home = False
        for line in open(REPORT, encoding="utf-8", errors="replace"):
            if "still the home screen" in line:
                home = True
            if not line.startswith("screen="):
                continue
            fields = dict(
                part.split("=", 1) for part in line.split() if "=" in part
            )
            parts.append(
                f"{fields.get('screen', '?')}:r{fields.get('ready', '?')}a{fields.get('alive', '?')}"
            )
        summary = ("home " if home else "") + " ".join(parts)
        summary = summary[:140]
    state = "failure" if os.environ.get("LASTCHAT_SHOTS_FAILED") == "1" else "success"
    status, _ = request(
        "POST",
        f"{ROOT}/statuses/{COMMIT}",
        {
            "state": state,
            "context": "lastchat/screenshots",
            "description": summary or "screenshot report",
        },
    )
    print(f"screenshot status api {status}")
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
