#!/usr/bin/env bash
# Builds a few short MP3 files with cover art so the emulator has a library to show.
set -euo pipefail

OUT_DIR="sample-music"
rm -rf "$OUT_DIR"
mkdir -p "$OUT_DIR"

make_track() {
  local file="$1" title="$2" artist="$3" album="$4" freq="$5" color_a="$6" color_b="$7"

  ffmpeg -y -loglevel error \
    -f lavfi -i "sine=frequency=${freq}:duration=24" \
    -f lavfi -i "gradients=s=600x600:c0=${color_a}:c1=${color_b}:x0=0:y0=0:x1=600:y1=600:duration=1" \
    -map 0:a -map 1:v -frames:v 1 \
    -c:a libmp3lame -b:a 128k -c:v mjpeg -q:v 3 \
    -id3v2_version 3 \
    -metadata title="$title" \
    -metadata artist="$artist" \
    -metadata album="$album" \
    -metadata date="2025" \
    -metadata:s:v title="Album cover" \
    -metadata:s:v comment="Cover (front)" \
    "$OUT_DIR/$file.mp3"
}

make_track "01" "Midnight Drive" "Layla Hassan" "Night Roads" 220 "#8B5CF6" "#1B1130"
make_track "02" "Cairo Lights" "Layla Hassan" "Night Roads" 262 "#6D28D9" "#0F172A"
make_track "03" "Slow Morning" "Omar Fathy" "Quiet Hours" 330 "#0EA5E9" "#0B1120"
make_track "04" "Paper Boats" "Omar Fathy" "Quiet Hours" 392 "#14B8A6" "#0B1A18"
make_track "05" "نغم الصبح" "ساجد" "أغاني عربية" 440 "#F59E0B" "#1C1207"
make_track "06" "الطريق الطويل" "ساجد" "أغاني عربية" 523 "#EC4899" "#1A0A14"

ls -l "$OUT_DIR"
