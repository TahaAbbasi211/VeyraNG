#!/usr/bin/env bash
# Waits for the phone to be unlocked, then runs the full VPN verification chain:
# install APKs -> check always-on auto-start -> instrumented connect fallback ->
# tunnel proof (tun interface, dumpsys VPN, public-IP compare) -> 5x disconnect/connect
# via UI automation. All output goes to a single evidence file (mask secrets later).
set -u
A="/c/AndroidDev/sdk/platform-tools/adb.exe"
EV="${1:-C:/Users/tahaa/AppData/Local/Temp/veyra-verify.txt}"
SRV="C:/Users/tahaa/AppData/Local/Temp/veyra-srv.json"
EVW="C:\\Users\\tahaa\\AppData\\Local\\Temp\\veyra-verify.txt"

say() { echo "[$(date +%H:%M:%S)] $*" >> "$EVW"; }

LINK=$(python -I -c "import json; d=json.load(open(r'$SRV')); print(d[0]['rawLink'])")
NAME=$(python -I -c "import json; d=json.load(open(r'$SRV')); print(d[0]['name'][:20])")

# ---- 0. baseline public IP while no VPN is up ----
BASE_IP=$("$A" shell "curl -s --max-time 10 https://api.ipify.org" 2>/dev/null | tr -d '\r\n')
say "baseline_public_ip=${BASE_IP}"

# ---- 1. wait for first unlock (keyguard gone) ----
say "waiting for unlock..."
while true; do
  SHOW=$("$A" shell "dumpsys window policy" 2>/dev/null | grep -m1 'showing=' | tr -d ' \r')
  [ "$SHOW" = "showing=false" ] && break
  sleep 3
done
say "UNLOCKED"
sleep 6   # let the system fire the armed Always-on start

"$A" logcat -c

# ---- 2. check whether the system already started the VPN ----
TUN_COUNT=$("$A" shell "ip addr" 2>/dev/null | grep -cE 'tun[0-9]|xray')
say "tun_interfaces_after_unlock=$TUN_COUNT"
"$A" shell "ip addr | grep -E 'tun[0-9]|xray'" >> "$EVW" 2>&1

# ---- 3. best-effort installs (needed only for the instrumented fallback) ----
"$A" install -r app/build/outputs/apk/debug/app-arm64-v8a-debug.apk >> "$EVW" 2>&1 || say "app install skipped/failed (MIUI)"
"$A" install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk >> "$EVW" 2>&1 || say "test apk install skipped/failed (MIUI)"

# ---- 4. if not connected, drive the UI like a user would ----
if [ "$TUN_COUNT" -eq 0 ]; then
  say "no tun; launching app UI"
  "$A" shell "am start -n com.veyra.vpn.debug/com.veyra.vpn.MainActivity" >> "$EVW" 2>&1
  sleep 4
  "$A" shell "uiautomator dump /sdcard/ui.xml" >/dev/null 2>&1
  "$A" exec-out "cat /sdcard/ui.xml" > /tmp/ui.xml 2>/dev/null
  if grep -q "Enter your activation code\|کد فعال" /tmp/ui.xml; then
    say "activation screen: entering preview code"
    "$A" shell "input tap 540 800"   # focus the code field (best effort)
    sleep 1
    "$A" shell "input text VEYRA-2026" >> "$EVW" 2>&1
    sleep 1
    ACT=$("$A" exec-out "cat /sdcard/ui.xml" 2>/dev/null | grep -oE 'text="Activate[^"]*"[^>]*bounds="\[[0-9]+,\[?([0-9]+)\.' | head -1)
    "$A" shell "uiautomator dump /sdcard/ui.xml" >/dev/null 2>&1
    "$A" exec-out "cat /sdcard/ui.xml" > /tmp/ui.xml 2>/dev/null
    B=$(python -I - <<PYEOF
import re, io
s = io.open('/tmp/ui.xml', encoding='utf-8', errors='replace').read()
m = re.search(r'text="Activate"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', s)
print((int(m.group(1)) + int(m.group(3))) // 2, (int(m.group(2)) + int(m.group(4))) // 2) if m else print("")
PYEOF
)
    [ -n "$B" ] && "$A" shell "input tap $B" && say "tapped Activate at $B"
    sleep 3
    "$A" shell "uiautomator dump /sdcard/ui.xml" >/dev/null 2>&1
    "$A" exec-out "cat /sdcard/ui.xml" > /tmp/ui.xml 2>/dev/null
  fi
  B=$(python -I - <<PYEOF
import re, io
s = io.open('/tmp/ui.xml', encoding='utf-8', errors='replace').read()
m = re.search(r'content-desc="Connect VPN"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', s)
print((int(m.group(1)) + int(m.group(3))) // 2, (int(m.group(2)) + int(m.group(4))) // 2) if m else print("")
PYEOF
)
  if [ -n "$B" ]; then
    say "tapping Connect at $B"
    "$A" shell "input tap $B"
    sleep 10
    "$A" shell "screencap -p /sdcard/connect1.png" >> "$EVW" 2>&1
    "$A" exec-out "cat /sdcard/connect1.png" > /tmp/connect1.png 2>/dev/null
  else
    say "Connect button not found in dump"
  fi
fi

# ---- 5. instrumented connect fallback (runs the service directly, UI-free) ----
TUN_COUNT=$("$A" shell "ip addr" 2>/dev/null | grep -cE 'tun[0-9]|xray')
if [ "$TUN_COUNT" -eq 0 ]; then
  say "still no tun; running instrumented connect test"
  "$A" shell "am instrument -w -e rawLink \"$LINK\" -e name \"$NAME\" com.veyra.vpn.debug.test/androidx.test.runner.AndroidJUnitRunner" >> "$EVW" 2>&1
  sleep 5
fi

# ---- 6. tunnel proof ----
say "=== tunnel proof ==="
"$A" shell "dumpsys connectivity" >> "$EVW" 2>/dev/null
VPN_IP=$("$A" shell "curl -s --max-time 15 https://api.ipify.org" 2>/dev/null | tr -d '\r\n')
say "baseline_public_ip=${BASE_IP}"
say "vpn_public_ip=${VPN_IP}"
say "ip_compare_differs=$([ -n "$BASE_IP" ] && [ -n "$VPN_IP" ] && [ "$BASE_IP" != "$VPN_IP" ] && echo YES || echo NO)"
"$A" shell "ip addr | grep -E 'tun[0-9]|xray'" >> "$EVW" 2>&1
"$A" shell "dumpsys vpn" >> "$EVW" 2>/dev/null

# ---- 7. app-private error log + VeyraVPN logcat (redacted by the app itself) ----
say "=== errors.log ==="
"$A" shell "run-as com.veyra.vpn.debug cat files/logs/errors.log" >> "$EVW" 2>&1
say "=== logcat VeyraVPN ==="
"$A" logcat -d -s VeyraVPN:* >> "$EVW" 2>&1

# ---- 8. five disconnect/connect cycles via UI ----
say "=== 5x reconnect cycle ==="
"$A" shell "am start -n com.veyra.vpn.debug/com.veyra.vpn.MainActivity" >/dev/null 2>&1
sleep 4
for i in 1 2 3 4 5; do
  "$A" shell "uiautomator dump /sdcard/ui.xml" >/dev/null 2>&1
  "$A" exec-out "cat /sdcard/ui.xml" > /tmp/ui.xml 2>/dev/null
  DESC=$(grep -qE 'content-desc="Disconnect VPN"' /tmp/ui.xml && echo "Disconnect VPN" || echo "Connect VPN")
  B=$(python -I - "$DESC" <<PYEOF
import re, io, sys
want = sys.argv[1]
s = io.open('/tmp/ui.xml', encoding='utf-8', errors='replace').read()
m = re.search('content-desc="' + want + '"[^>]*bounds="\\[(\\d+),(\\d+)\\]\\[(\\d+),(\\d+)\\]"', s)
print((int(m.group(1)) + int(m.group(3))) // 2, (int(m.group(2)) + int(m.group(4))) // 2) if m else print("")
PYEOF
)
  if [ -z "$B" ]; then say "cycle $i: button '$DESC' not found"; continue; fi
  "$A" shell "input tap $B"
  sleep 9
  T=$("$A" shell "ip addr" 2>/dev/null | grep -cE 'tun[0-9]|xray')
  PHASE=$("$A" logcat -d -s VeyraVPN:* 2>/dev/null | tail -1 | cut -c1-80)
  say "cycle $i: desc=$DESC tun=$TUN_COUNT-after=$T lastlog=$PHASE"
done

say "=== final state ==="
"$A" shell "dumpsys window policy | grep -m1 'showing='" >> "$EVW" 2>&1
"$A" shell "ps -A | grep -c veyra" >> "$EVW" 2>&1
say "DONE - evidence at $EVW"
