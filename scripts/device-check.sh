#!/usr/bin/env bash
# Runs inside the emulator step. Takes the repository and the run number as
# arguments because the emulator action executes each script line separately,
# so shell variables do not survive from one line to the next.
set -euo pipefail

repo="${1:?repository is required}"
run="${2:?run number is required}"

url="https://github.com/${repo}/releases/download/v0.2.${run}/nagham-${run}.apk"
echo "Published file: ${url}"

adb wait-for-device
adb shell getprop ro.build.version.sdk
adb shell getprop ro.build.version.release

curl -fL -o /tmp/published.apk "$url"
ls -l /tmp/published.apk
sha256sum /tmp/published.apk
sha256sum "built/nagham-${run}.apk"
cmp /tmp/published.apk "built/nagham-${run}.apk" && echo "published file is byte-identical to the build"

echo "=== Does the previous build fail on Android 16 the way the phone did? ==="
if curl -fsL -o /tmp/old.apk "https://github.com/${repo}/releases/download/v0.1.6/nagham-6-debug.apk"; then
  adb install /tmp/old.apk || echo "previous build was refused on Android 16, which matches the phone"
else
  echo "could not fetch the previous build"
fi

# The old build used a different key, so it has to go before the new one lands.
adb uninstall com.saged.nagham || true

echo "=== Installing the new build ==="
adb install /tmp/published.apk
adb shell pm list packages | grep com.saged.nagham
adb shell dumpsys package com.saged.nagham | grep -E "versionName|targetSdk|primaryCpuAbi" | head -5

adb shell mkdir -p /sdcard/Music
adb push sample-music/. /sdcard/Music/
python3 scripts/capture.py

echo "=== Duplicates: the same song in three places ==="
python3 scripts/duplicates-test.py

echo "=== Large library: a few thousand tracks ==="
python3 scripts/large-library-test.py
