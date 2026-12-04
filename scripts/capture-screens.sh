#!/usr/bin/env bash
# Captures the app's screens via adb (device must be unlocked). Usage:
#   capture-screens.sh <outdir>   e.g. docs/screenshots/after
# Screens: home, servers, settings, account, split, logs, about.
set -u
A="${ADB:-${ANDROID_HOME:+${ANDROID_HOME}/platform-tools/adb}}"
A="${A:-adb}"
OUT="${1:-after}"
DIR="$OUT"
mkdir -p "$DIR"
TMP_DIR="${TMPDIR:-${TEMP:-/tmp}}"
UI="$TMP_DIR/cap-ui.xml"

shot() {
  sleep 1
  "$A" shell "screencap -p /sdcard/cap.png" >/dev/null 2>&1
  "$A" exec-out "cat /sdcard/cap.png" > "$DIR/$1.png" 2>/dev/null
  echo "captured $1"
}

find_tap() { # regex over the current dump -> "x y" or ""
  python -I - "$UI" "$1" <<'PY'
import re, io, sys
s = io.open(sys.argv[1], encoding='utf-8', errors='replace').read()
m = re.search(sys.argv[2], s)
print(f"{(int(m.group(1))+int(m.group(3)))//2} {(int(m.group(2))+int(m.group(4)))//2}" if m else "")
PY
}

tap_text() { # regex -> taps the first match
  "$A" shell "uiautomator dump /sdcard/cap.xml" >/dev/null 2>&1
  "$A" exec-out "cat /sdcard/cap.xml" > "$UI" 2>/dev/null
  TAP=$(find_tap "$1")
  if [ -n "$TAP" ]; then
    "$A" shell "input tap $TAP"
    sleep 1.5
    echo "tapped ($TAP)"
  else
    echo "tap target not found"
  fi
}

"$A" shell "am start -n com.veyra.vpn.debug/com.veyra.vpn.MainActivity" >/dev/null 2>&1
sleep 2.5
shot 01-home

"$A" shell "input tap 540 2306"
sleep 1.5
shot 02-servers

"$A" shell "input tap 860 2306"
sleep 1.5
shot 03-settings

tap_text '"(Open account|Manage account)"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"'
shot 04-account
"$A" shell "input keyevent 4"
sleep 1

"$A" shell "input swipe 540 1900 540 500 400"
sleep 1
tap_text '"Per-app proxy"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"'
shot 05-split
"$A" shell "input keyevent 4"
sleep 1

"$A" shell "input swipe 540 1900 540 500 400"
sleep 1
tap_text '"Connection logs"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"'
shot 06-logs
"$A" shell "input keyevent 4"
sleep 1

"$A" shell "input swipe 540 1900 540 500 400"
sleep 1
tap_text '"About and licenses"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"'
shot 07-about
"$A" shell "input keyevent 4"
sleep 1
"$A" shell "input tap 221 2306"
echo "done -> $DIR"
