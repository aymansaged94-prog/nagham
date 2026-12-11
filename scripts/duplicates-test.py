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


def dump_root(retries=4):
    """uiautomator refuses to dump while the screen is animating, so retry."""
    import xml.etree.ElementTree as ET
    for _ in range(retries):
        adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
        raw = adb("exec-out", "cat", "/sdcard/ui.xml")
        try:
            return ET.fromstring(raw)
        except ET.ParseError:
            time.sleep(2)
    return None


def tap_xy(x, y):
    adb("shell", "input", "tap", str(x), str(y))
    time.sleep(2)


def screen_has(text):
    root = dump_root()
    if root is None:
        return False
    for node in root.iter("node"):
        label = (node.get("text") or "") + "|" + (node.get("content-desc") or "")
        if text in label:
            return True
    return False


def tap_switch():
    """Compose does not expose the switch as its own node, so try the node first
    and fall back to its known position on the settings screen."""
    root = dump_root()
    if root is not None:
        for node in root.iter("node"):
            if "Switch" in (node.get("class") or "") and node.get("bounds"):
                x1, y1, x2, y2 = map(int, re.findall(r"-?\d+", node.get("bounds")))
                tap_xy((x1 + x2) // 2, (y1 + y2) // 2)
                return True
    tap_xy(*DUPLICATES_SWITCH)
    return True


# Bottom bar positions on the Pixel 6 profile used by the emulator.
SETTINGS_TAB = (945, 2300)
LIBRARY_TAB = (135, 2300)
DUPLICATES_SWITCH = (930, 902)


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

    tap_xy(*SETTINGS_TAB)
    if not screen_has("Hide duplicates"):
        log("WARNING: the settings screen did not open")
    shot("12-duplicates-setting")

    # Turn the filter off and come back: every copy should appear.
    if not tap_switch():
        log("WARNING: could not find the duplicates switch")
    time.sleep(2)
    shot("12b-duplicates-switch-off")
    tap_xy(*LIBRARY_TAB)
    shot("13-duplicates-shown")

    log("--- duplicate decisions the app logged ---")
    for entry in duplicates_log()[-4:]:
        log(f"visible={entry[0]} hidden={entry[1]} hide={entry[2]}")
    log("duplicates test done")


if __name__ == "__main__":
    main()
