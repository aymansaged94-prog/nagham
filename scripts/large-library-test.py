#!/usr/bin/env python3
"""Fill the emulator with a few thousand tracks, then measure load time and scrolling."""
import os
import re
import subprocess
import time

TRACKS = 3000
FOLDERS = [
    "/sdcard/Music/Library/Arabic",
    "/sdcard/Music/Library/English",
    "/sdcard/Music/Downloaded/Albums",
    "/sdcard/Music/Downloaded/Singles",
    "/sdcard/Music/Study",
]
PKG = "com.saged.nagham"
OUT = "screenshots"


def adb(*args, check=False):
    result = subprocess.run(["adb", *args], capture_output=True, text=True)
    if check and result.returncode != 0:
        raise SystemExit(f"adb {' '.join(args)} failed: {result.stderr}")
    return result.stdout


def log(message):
    print(message, flush=True)


def media_state():
    """Rows in the media index, and how many of them have finished scanning."""
    out = adb("shell", "content", "query", "--uri", "content://media/external/audio/media",
              "--projection", "duration")
    rows = out.count("Row:")
    pending = out.count("duration=NULL")
    return rows, rows - pending


def scan():
    adb("shell", "content", "call", "--uri", "content://media/", "--method",
        "scan_volume", "--arg", "external_primary")
    adb("shell", "am", "broadcast", "-a", "android.intent.action.MEDIA_MOUNTED",
        "-d", "file:///sdcard")


def wait_scanned(target, timeout=600):
    """A row only becomes visible to other apps once the scanner has read its
    metadata, so waiting for the row count alone is not enough."""
    deadline = time.time() + timeout
    while time.time() < deadline:
        rows, scanned = media_state()
        log(f"media rows={rows} scanned={scanned}")
        if scanned >= int(target * 0.9):
            return scanned
        scan()
        time.sleep(15)
    return media_state()[1]


def make_library():
    adb("shell", "mkdir", "-p", FOLDERS[0], check=True)
    adb("push", "sample-music/01.mp3", "/sdcard/Music/base.mp3", check=True)
    per_folder = TRACKS // len(FOLDERS)
    for index, folder in enumerate(FOLDERS):
        script = (
            f"mkdir -p {folder} && cd {folder} && "
            f"for i in $(seq 1 {per_folder}); do cp /sdcard/Music/base.mp3 "
            f"\"Track {index * per_folder}-$i.mp3\"; done"
        )
        log(f"creating tracks in {folder}")
        adb("shell", script, check=True)


def measure_load():
    adb("shell", "am", "force-stop", PKG)
    adb("logcat", "-c")
    started = time.time()
    start_output = adb("shell", "am", "start", "-W", "-n", f"{PKG}/.MainActivity")
    total_time = re.search(r"TotalTime: (\d+)", start_output)
    deadline = time.time() + 120
    matches = []
    while time.time() < deadline:
        out = adb("logcat", "-d", "-s", "Nagham:D")
        matches = re.findall(r"Loaded (\d+) songs in (\d+) ms", out)
        if matches:
            break
        time.sleep(2)
    elapsed = int((time.time() - started) * 1000)
    if matches:
        count, read_ms = matches[-1]
        log(f"MEASURE load: app read {count} songs, library query took {read_ms} ms")
    else:
        log("MEASURE load: the app never logged a library read")
    if total_time:
        log(f"MEASURE cold start: am reported TotalTime {total_time.group(1)} ms")
    log(f"MEASURE wall clock from launch to library on screen: about {elapsed} ms")


def measure_scroll():
    open_tab("Songs")
    time.sleep(1)
    adb("shell", "dumpsys", "gfxinfo", PKG, "reset")
    for _ in range(12):
        adb("shell", "input", "swipe", "540", "1900", "540", "500", "150")
    time.sleep(2)
    output = adb("shell", "dumpsys", "gfxinfo", PKG)
    total = re.search(r"Total frames rendered: (\d+)", output)
    janky = re.search(r"Janky frames: (\d+) \(([\d.]+)%\)", output)
    p90 = re.search(r"90th percentile: (\d+)ms", output)
    p95 = re.search(r"95th percentile: (\d+)ms", output)
    p99 = re.search(r"99th percentile: (\d+)ms", output)
    if total:
        log(f"MEASURE scroll: {total.group(1)} frames rendered during 12 swipes")
    if janky:
        log(f"MEASURE scroll: {janky.group(1)} janky frames ({janky.group(2)}%)")
    if p90 and p95 and p99:
        log(f"MEASURE scroll: frame time p90 {p90.group(1)} ms, "
            f"p95 {p95.group(1)} ms, p99 {p99.group(1)} ms")


def shot(name):
    time.sleep(1.5)
    with open(f"{OUT}/{name}.png", "wb") as fh:
        fh.write(subprocess.run(["adb", "exec-out", "screencap", "-p"],
                                capture_output=True).stdout)
    log(f"saved {name}")


def open_tab(label):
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


def main():
    subprocess.run(["mkdir", "-p", OUT], check=True)
    make_library()
    scanned = wait_scanned(TRACKS)
    log(f"media index: {scanned} of {TRACKS} tracks finished scanning")
    adb("shell", "am", "force-stop", PKG)
    time.sleep(1)
    measure_load()
    shot("09-large-library")
    measure_scroll()
    if open_tab("Folders"):
        shot("10-large-folders")
    log("large library test done")


if __name__ == "__main__":
    main()
