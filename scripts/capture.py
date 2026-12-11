#!/usr/bin/env python3
"""Drive the installed app on an emulator and save screenshots."""
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

OUT = "screenshots"
PKG = "com.saged.nagham"


def adb(*args, capture=False):
    cmd = ["adb"] + list(args)
    if capture:
        return subprocess.run(cmd, check=True, capture_output=True).stdout
    subprocess.run(cmd, check=True)
    return b""


def shot(name):
    time.sleep(1.2)
    with open(f"{OUT}/{name}.png", "wb") as fh:
        fh.write(adb("exec-out", "screencap", "-p", capture=True))
    print("saved", name)


def dump():
    adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
    raw = adb("exec-out", "cat", "/sdcard/ui.xml", capture=True)
    return ET.fromstring(raw.decode("utf-8", "ignore"))


def tap_text(text, index=0, timeout=20):
    deadline = time.time() + timeout
    while time.time() < deadline:
        try:
            root = dump()
        except ET.ParseError:
            time.sleep(1)
            continue
        hits = []
        for node in root.iter("node"):
            label = (node.get("text") or "") + "|" + (node.get("content-desc") or "")
            if text in label and node.get("bounds"):
                hits.append(node.get("bounds"))
        if len(hits) > index:
            x1, y1, x2, y2 = map(int, re.findall(r"-?\d+", hits[index]))
            adb("shell", "input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2))
            time.sleep(1.5)
            return True
        time.sleep(1)
    print(f"could not find {text!r}", file=sys.stderr)
    return False


def main():
    subprocess.run(["mkdir", "-p", OUT], check=True)

    adb("shell", "pm", "grant", PKG, "android.permission.READ_MEDIA_AUDIO")
    adb("shell", "pm", "grant", PKG, "android.permission.POST_NOTIFICATIONS")
    adb("shell", "am", "force-stop", PKG)
    adb("shell", "am", "start", "-n", f"{PKG}/.MainActivity")
    time.sleep(6)
    shot("01-library")

    tap_text("Albums")
    shot("02-albums")

    tap_text("Songs")
    tap_text("Midnight Drive")
    shot("03-now-playing")

    tap_text("Play", index=0)
    shot("04-now-playing-playing")

    adb("shell", "input", "keyevent", "4")  # back
    time.sleep(1.5)

    tap_text("Search")
    shot("05-search-empty")
    tap_text("Songs, artists, albums")
    adb("shell", "input", "text", "Layla")
    time.sleep(1.5)
    shot("06-search-results")

    tap_text("Liked")
    shot("07-liked")

    tap_text("Settings")
    shot("08-settings")

    print("done")


if __name__ == "__main__":
    main()
