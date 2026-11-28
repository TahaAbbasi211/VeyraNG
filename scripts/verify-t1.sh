#!/usr/bin/env bash
# Task-1 verification with retries across re-locks: waits for unlock, then drives
# Servers tab -> FAB -> sheet -> Manual form -> Save-disabled evidence. Screenshots kept.
set -u
A="/c/AndroidDev/sdk/platform-tools/adb.exe"
EVW="C:\\Users\\tahaa\\AppData\\Local\\Temp\\veyra-t1.txt"
UI="C:/Users/tahaa/AppData/Local/Temp/veyra-t1-ui.xml"
say() { echo "[$(date +%H:%M:%S)] $*" >> "$EVW"; }

unlock_guard() {
  SHOW=$("$A" shell "dumpsys window policy" 2>/dev/null | grep -m1 'showing=' | tr -d ' \r')
  [ "$SHOW" = "showing=false" ]
}

center_for() { # regex file -> "x y" | ""
  python -I "$2" <<PY
import re, io, sys
s = io.open(sys.argv[1], encoding='utf-8', errors='replace').read()
m = re.search(r'''$1''', s)
print(f"{(int(m.group(1))+int(m.group(3)))//2} {(int(m.group(2))+int(m.group(4)))//2}" if m else "")
PY
}

say "waiting for unlock (retry mode)..."
"$A" shell "settings put global stay_on_while_plugged_in 7" >/dev/null
"$A" shell "am start -n com.veyra.vpn.debug/com.veyra.vpn.MainActivity" >/dev/null 2>&1

TAB_PAT='(content-desc|text)="[^"]*(Servers|سرورها)[^"]*"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"'
FAB_PAT='Add configuration[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"'
MANUAL_PAT='Manual server \(form\)[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"'

STEP=0
FOUND_FAB=0
FOUND_SHEET=0
while [ $STEP -lt 60 ]; do
  if ! unlock_guard; then
    sleep 3
    continue
  fi
  "$A" shell "uiautomator dump /sdcard/t1.xml" >/dev/null 2>&1
  "$A" exec-out "cat /sdcard/t1.xml" > "$UI" 2>/dev/null
  STEP=$((STEP+1))

  if [ $FOUND_SHEET -eq 0 ] && [ $FOUND_FAB -eq 0 ]; then
    TAP=$(center_for "$TAB_PAT" "$UI")
    if [ -n "$TAP" ]; then
      "$A" shell "input tap $TAP"
      sleep 1.5
      continue
    fi
    TAP=$(center_for "$FAB_PAT" "$UI")
    if [ -n "$TAP" ]; then
      say "FAB found at $TAP (step $STEP)"
      "$A" shell "input tap $TAP"
      sleep 1.5
      "$A" shell "screencap -p /sdcard/t1-sheet.png" >/dev/null 2>&1
      FOUND_FAB=1
      continue
    fi
    continue
  fi

  if [ $FOUND_FAB -eq 1 ] && [ $FOUND_SHEET -eq 0 ]; then
    "$A" exec-out "cat /sdcard/t1.xml" > "$UI" 2>/dev/null
    python -I "$UI" >> "$EVW" <<'PY'
import re, io, sys
s = io.open(sys.argv[1], encoding='utf-8', errors='replace').read()
opts = ['Paste from clipboard', 'Import from file', 'Add HTTP proxy', 'Manual server (form)']
print('sheet options present:', {o: (o in s) for o in opts})
PY
    TAP=$(center_for "$MANUAL_PAT" "$UI")
    if [ -n "$TAP" ]; then
      say "sheet ok; tapping Manual form at $TAP"
      "$A" shell "screencap -p /sdcard/t1-sheet.png" >/dev/null 2>&1
      "$A" exec-out "cat /sdcard/t1-sheet.png" > "C:/Users/tahaa/AppData/Local/Temp/t1-sheet.png" 2>/dev/null
      "$A" shell "input tap $TAP"
      sleep 2
      FOUND_SHEET=1
    fi
    continue
  fi

  if [ $FOUND_SHEET -eq 1 ]; then
    "$A" shell "screencap -p /sdcard/t1-form.png" >/dev/null 2>&1
    "$A" exec-out "cat /sdcard/t1-form.png" > "C:/Users/tahaa/AppData/Local/Temp/t1-form.png" 2>/dev/null
    python -I "$UI" >> "$EVW" <<'PY'
import re, io, sys
s = io.open(sys.argv[1], encoding='utf-8', errors='replace').read()
chips = all(p in s for p in ['VLESS','VMESS','TROJAN','SHADOWSOCKS','SOCKS','HTTP','HYSTERIA2','WIREGUARD'])
print('form protocol chips present:', chips)
save_disabled = re.search(r'text="Add server"[^>]*enabled="false"', s) is not None
print('Save disabled while form empty (enabled=false found):', save_disabled)
PY
    say "DONE"
    break
  fi
done
"$A" shell "settings put global stay_on_while_plugged_in 0" >/dev/null
say "watcher finished"
