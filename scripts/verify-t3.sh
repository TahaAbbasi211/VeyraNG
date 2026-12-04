#!/usr/bin/env bash
# Captures the redesigned screens ONLY when Veyra is the foreground app.
# For each screen: bring Veyra front, tap the right tab, verify the expected marker
# text via uiautomator, then screencap. Retries per screen; skips if the user is
# interacting with another app (foreground check).
set -u
A="${ADB:-${ANDROID_HOME:+${ANDROID_HOME}/platform-tools/adb}}"
A="${A:-adb}"
REPO_ROOT="$(cd "$(dirname "$0")/.." && pwd)"
OUT="${1:-$REPO_ROOT/docs/screenshots/after}"
TMP_DIR="${TMPDIR:-${TEMP:-/tmp}}"
UI="$TMP_DIR/t3-ui.xml"

foreground_is_veyra() {
  "$A" shell "dumpsys activity activities" 2>/dev/null | grep -q "topResumedActivity=.*com.veyra.vpn.debug"
}

wait_foreground() {
  "$A" shell "am start -n com.veyra.vpn.debug/com.veyra.vpn.MainActivity" >/dev/null 2>&1
  for i in 1 2 3 4 5 6; do
    if foreground_is_veyra; then return 0; fi
    sleep 3
    "$A" shell "am start -n com.veyra.vpn.debug/com.veyra.vpn.MainActivity" >/dev/null 2>&1
  done
  return 1
}

shot_named() { # name
  mkdir -p "$OUT"
  "$A" shell "screencap -p /sdcard/t3.png" >/dev/null 2>&1
  "$A" exec-out "cat /sdcard/t3.png" > "$OUT/$1.png" 2>/dev/null
  echo "captured $1"
}

verify_and_shoot() { # name marker_regex tab_x tab_y
  local name="$1" marker="$2" tx="$3" ty="$4"
  for attempt in 1 2 3 4 5 6; do
    if ! wait_foreground; then echo "fg fail $name"; continue; fi
    sleep 1
    "$A" shell "input tap $tx $ty" >/dev/null 2>&1
    sleep 1.5
    "$A" shell "uiautomator dump /sdcard/t3.xml" >/dev/null 2>&1
    "$A" exec-out "cat /sdcard/t3.xml" > "$UI" 2>/dev/null
    if python -I - "$UI" "$marker" <<'PY'
import re, io, sys
s = io.open(sys.argv[1], encoding='utf-8', errors='replace').read()
sys.exit(0 if re.search(sys.argv[2], s) else 1)
PY
    then
      shot_named "$name"
      return 0
    fi
    sleep 2
  done
  echo "FAILED to capture $name"
}

# Home tab first (221), then each screen.
verify_and_shoot 01-home "YOUR PRIVATE NETWORK|home_eyebrow|Protected|Not connected|Connection issue" 221 2306
verify_and_shoot 02-servers "Choose where your traffic exits|Test all" 540 2306
verify_and_shoot 03-settings "Appearance|Add quick settings tile|settings" 860 2306
# From Settings: account
verify_and_shoot 04-account "Subscription details|Manage account|Plan|Expires" 860 2306
echo "NOTE: account/split/logs/about need in-Settings taps; capturing via fixed coords with foreground guard:"
capture_inner() { # marker regex tapx tapy name
  local marker="$1" tx="$2" ty="$3" name="$4"
  if ! foreground_is_veyra; then
    "$A" shell "am start -n com.veyra.vpn.debug/com.veyra.vpn.MainActivity" >/dev/null 2>&1
    sleep 2
  fi
  "$A" shell "input tap $tx $ty" >/dev/null 2>&1
  sleep 1.5
  "$A" shell "uiautomator dump /sdcard/t3.xml" >/dev/null 2>&1
  "$A" exec-out "cat /sdcard/t3.xml" > "$UI" 2>/dev/null
  if python -I - "$UI" "$marker" <<'PY'
import re, io, sys
s = io.open(sys.argv[1], encoding='utf-8', errors='replace').read()
sys.exit(0 if re.search(sys.argv[2], s) else 1)
PY
  then
    shot_named "$name"
  else
    echo "FAILED inner capture $name"
  fi
}

# account via settings card
capture_inner '"Manage account"' 409 485 04-account
"$A" shell "input keyevent 4" >/dev/null 2>&1; sleep 1
# split via scrolled settings
"$A" shell "input swipe 540 1900 540 600 400" >/dev/null 2>&1; sleep 1
capture_inner '"Per-app proxy"' 385 309 05-split
"$A" shell "input keyevent 4" >/dev/null 2>&1; sleep 1
capture_inner '"Connection logs"' 402 1268 06-logs
"$A" shell "input keyevent 4" >/dev/null 2>&1; sleep 1
capture_inner '"About and licenses"' 432 1668 07-about
"$A" shell "input keyevent 4" >/dev/null 2>&1
echo "ALL DONE"
