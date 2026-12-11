#!/usr/bin/env python3
"""Install the build on the emulator, wait for the media library, and screenshot every screen."""
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

OUT = "screenshots"
PKG = "com.saged.nagham"
MUSIC_DIR = "/sdcard/Music"


def sh(*args):
    return subprocess.run(["adb"] + list(args), check=False, capture_output=True)


def adb(*args, check=True):
    result = subprocess.run(["adb"] + list(args), check=check, capture_output=True)
    return result.stdout


def log(message):
    print(message, flush=True)


def shot(name):
    time.sleep(1.5)
    with open(f"{OUT}/{name}.png", "wb") as fh:
        fh.write(adb("exec-out", "screencap", "-p"))
    log(f"saved {name}")


def dump():
    sh("shell", "uiautomator", "dump", "/sdcard/ui.xml")
    raw = adb("exec-out", "cat", "/sdcard/ui.xml")
    return ET.fromstring(raw.decode("utf-8", "ignore"))


def wait_for_text(text, timeout=25):
    deadline = time.time() + timeout
    while time.time() < deadline:
        try:
            for node in dump().iter("node"):
                label = (node.get("text") or "") + "|" + (node.get("content-desc") or "")
                if text in label:
                    return True
        except ET.ParseError:
            pass
        time.sleep(1)
    return False


def tap_text(text, index=0, timeout=25):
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
    log(f"WARNING: could not tap {text!r}")
    return False


def ensure_app():
    """Bring the app back to the front if something navigated away from it."""
    focus = subprocess.run(
        ["adb", "shell", "dumpsys", "window"], capture_output=True
    ).stdout.decode("utf-8", "ignore")
    if PKG not in focus:
        log("app is not in front, relaunching")
        adb("shell", "am", "start", "-n", f"{PKG}/.MainActivity")
        time.sleep(4)


def media_state():
    """Returns (rows, scanned) where scanned counts rows whose duration was read."""
    out = subprocess.run(
        ["adb", "shell", "content", "query", "--uri", "content://media/external/audio/media",
         "--projection", "title:duration"],
        capture_output=True,
    ).stdout.decode("utf-8", "ignore")
    rows = out.count("title=")
    scanned = sum(1 for line in out.splitlines() if "title=" in line and "duration=NULL" not in line)
    return rows, scanned


def nudge_scanner():
    sh("shell", "content", "call", "--uri", "content://media/", "--method",
       "scan_volume", "--arg", "external_primary")
    sh("shell", "am", "broadcast", "-a", "android.intent.action.MEDIA_MOUNTED",
       "-d", "file:///sdcard")
    files = subprocess.run(["adb", "shell", "ls", MUSIC_DIR], capture_output=True
                           ).stdout.decode("utf-8", "ignore").split()
    for name in files:
        if name.endswith(".mp3"):
            sh("shell", "am", "broadcast", "-a", "android.intent.action.MEDIA_SCANNER_SCAN_FILE",
               "-d", f"file://{MUSIC_DIR}/{name}")


def wait_for_media(timeout=180):
    """Pushed files are indexed asynchronously. Rows without a duration are still
    pending, and other apps cannot see pending rows, so wait for real metadata."""
    deadline = time.time() + timeout
    attempt = 0
    while time.time() < deadline:
        rows, scanned = media_state()
        log(f"media rows={rows} scanned={scanned}")
        if rows > 0 and scanned >= rows:
            log("MediaStore finished indexing the sample tracks")
            return True
        attempt += 1
        if attempt % 2 == 0:
            nudge_scanner()
        time.sleep(6)
    log("WARNING: MediaStore never finished indexing the pushed tracks")
    return False


def main():
    subprocess.run(["mkdir", "-p", OUT], check=True)

    adb("shell", "pm", "grant", PKG, "android.permission.READ_MEDIA_AUDIO")
    adb("shell", "pm", "grant", PKG, "android.permission.POST_NOTIFICATIONS")

    wait_for_media()

    adb("shell", "am", "force-stop", PKG)
    adb("shell", "am", "start", "-n", f"{PKG}/.MainActivity")
    time.sleep(6)

    ensure_app()

    # Diagnostics: what the media index actually holds, and what the app logged.
    print("--- media rows ---", flush=True)
    print(subprocess.run(
        ["adb", "shell", "content", "query", "--uri", "content://media/external/audio/media",
         "--projection", "title:is_music:duration:relative_path"],
        capture_output=True).stdout.decode("utf-8", "ignore"), flush=True)
    print("--- app log ---", flush=True)
    print(subprocess.run(["adb", "logcat", "-d", "-s", "Nagham:*", "AndroidRuntime:E"],
                         capture_output=True).stdout.decode("utf-8", "ignore"), flush=True)

    shot("01-library")

    if tap_text("Albums"):
        shot("02-albums")

    tap_text("Songs")
    time.sleep(1)

    # Prefer the track whose metadata finished scanning, it is the one with cover art.
    opened = tap_text("Cairo Lights") or tap_text("01")
    if opened:
        wait_for_text("NOW PLAYING", timeout=10)
        shot("03-now-playing")

        tap_text("Play")
        time.sleep(3)
        shot("04-now-playing-playing")

        # Back to the library, then check we really are back in the app.
        adb("shell", "input", "keyevent", "4")
        time.sleep(2)
        ensure_app()

    tap_text("Search")
    shot("05-search")

    if tap_text("Songs, artists, albums"):
        adb("shell", "input", "text", "Layla")
        time.sleep(2)
        adb("shell", "input", "keyevent", "111")  # close the keyboard
        time.sleep(1)
        shot("06-search-results")

    tap_text("Liked")
    shot("07-liked")

    tap_text("Settings")
    shot("08-settings")

    log("done")


if __name__ == "__main__":
    main()
