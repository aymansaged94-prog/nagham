#!/usr/bin/env python3
"""Put the same song in three places, with slightly different tags, and check the app hides the copies."""
import re
import subprocess
import time

PKG = "com.saged.nagham"
OUT = "screenshots"
BASE = "sample-music/01.mp3"


def adb(*args, check=False):
    result = subprocess.run(["adb", *args], capture_output=True, text=True)
    if check and result.returncode != 0:
        raise SystemExit(f"adb {' '.join(args)} failed: {result.stderr}")
    return result.stdout


def log(message):
    print(message, flush=True)


def shot(name):
    time.sleep(1.5)
    with open(f"{OUT}/{name}.png", "wb") as fh:
        fh.write(subprocess.run(["adb", "exec-out", "screencap", "-p"],
                                capture_output=True).stdout)
    log(f"saved {name}")


def scanned_rows():
    out = adb("shell", "content", "query", "--uri", "content://media/external/audio/media",
              "--projection", "duration")
    return out.count("Row:"), out.count("Row:") - out.count("duration=NULL")


def wait_scanned(expected, timeout=180):
    deadline = time.time() + timeout
    while time.time() < deadline:
        rows, scanned = scanned_rows()
        log(f"media rows={rows} scanned={scanned}")
        if scanned >= expected:
            return True
        adb("shell", "content", "call", "--uri", "content://media/", "--method",
            "scan_volume", "--arg", "external_primary")
        time.sleep(10)
    return False


def tap_text(label):
    adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
    raw = adb("exec-out", "cat", "/sdcard/ui.xml")
    import xml.etree.ElementTree as ET
    try:
        root = ET.fromstring(raw)
    except ET.ParseError:
        return False
    for node in root.iter("node"):
        text = (node.get("text") or "") + "|" + (node.get("content-desc") or "")
        if label in text and node.get("bounds"):
            x1, y1, x2, y2 = map(int, re.findall(r"-?\d+", node.get("bounds")))
            adb("shell", "input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2))
            time.sleep(1.5)
            return True
    return False


def duplicates_log():
    out = adb("logcat", "-d", "-s", "Nagham:D")
    matches = re.findall(r"Duplicates: (\d+) visible, (\d+) hidden \(hide=(\w+)\)", out)
    return matches


def main():
    subprocess.run(["mkdir", "-p", OUT], check=True)

    # A second copy of the same file, and a third with the same audio but tags in
    # different case, which is the awkward case: same song, different metadata.
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", BASE, "-c", "copy",
                    "-metadata", "title=midnight drive", "-metadata", "artist=layla hassan",
                    "/tmp/retagged.mp3"], check=True)

    adb("shell", "mkdir", "-p", "/sdcard/Music/Library/English", "/sdcard/Download",
        "/sdcard/Music/Other", check=True)
    adb("push", BASE, "/sdcard/Music/Library/English/Midnight Drive.mp3", check=True)
    adb("push", BASE, "/sdcard/Download/Midnight Drive.mp3", check=True)
    adb("push", "/tmp/retagged.mp3", "/sdcard/Music/Other/Midnight Drive.mp3", check=True)

    adb("shell", "am", "force-stop", PKG)
    wait_scanned(3)
    adb("shell", "am", "force-stop", PKG)
    adb("logcat", "-c")
    adb("shell", "am", "start", "-n", f"{PKG}/.MainActivity")
    time.sleep(8)
    shot("11-duplicates-hidden")

    tap_text("Settings")
    shot("12-duplicates-setting")

    # Turn the filter off and come back: every copy should appear.
    tap_text("Hide duplicates")
    time.sleep(2)
    tap_text("Library")
    shot("13-duplicates-shown")

    log("--- duplicate decisions the app logged ---")
    for entry in duplicates_log()[-4:]:
        log(f"visible={entry[0]} hidden={entry[1]} hide={entry[2]}")
    log("duplicates test done")


if __name__ == "__main__":
    main()
