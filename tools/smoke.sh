#!/usr/bin/env bash
# Emulator par app chala kar jaanch. Natije GitHub annotations mein.
PKG=com.myjarvis.app
APK=$(ls app/build/outputs/apk/full/debug/*.apk)
results=""
fail=0
note() { results="$results%0A$1"; echo "$1"; }
ok() { note "PASS $1"; }
bad() { note "FAIL $1"; fail=1; }

adb root
sleep 5
adb wait-for-device
adb install -r -g "$APK" || { echo "::error::APK install nahi hui"; exit 1; }
adb shell appops set $PKG SYSTEM_ALERT_WINDOW allow
APPUID=$(adb shell stat -c %u /data/data/$PKG | tr -d '\r')
adb shell mkdir -p /data/data/$PKG/shared_prefs

enable_screen() {
  adb shell settings put secure enabled_accessibility_services $PKG/$PKG.JarvisAccessibilityService
  adb shell settings put secure accessibility_enabled 1
  sleep 3
}

# Wahi raasta jo notification tap par chalta hai: andar saved command + token
run_command() {
  adb shell am force-stop $PKG
  adb shell input keyevent KEYCODE_HOME
  cat > /tmp/jarvis.xml <<XML
<?xml version='1.0' encoding='utf-8' standalone='yes' ?>
<map>
    <boolean name="welcomed" value="true" />
    <boolean name="speak" value="false" />
    <string name="run:t1">$1</string>
</map>
XML
  adb push /tmp/jarvis.xml /data/data/$PKG/shared_prefs/jarvis.xml >/dev/null
  adb shell chown -R $APPUID:$APPUID /data/data/$PKG/shared_prefs
  adb shell restorecon -R /data/data/$PKG/shared_prefs
  enable_screen
  adb shell am start -n $PKG/.MainActivity --es run t1 >/dev/null
  sleep 10
}

front() { adb shell dumpsys activity activities | grep -E "topResumedActivity|mResumedActivity" | head -n 1; }
last_chat() { adb shell cat /data/data/$PKG/files/store.json 2>/dev/null | tail -c 220 | tr -d '\r\n'; }

adb logcat -c

run_command "settings kholo"
front | grep -q com.android.settings && ok "Hinglish: settings kholo" || bad "settings kholo | front=$(front) | $(last_chat)"
adb shell am force-stop com.android.settings

run_command "सेटिंग्स खोलो"
front | grep -q com.android.settings && ok "Hindi: सेटिंग्स खोलो" || bad "सेटिंग्स खोलो | front=$(front) | $(last_chat)"
adb shell am force-stop com.android.settings

run_command "volume 100 percent karo"
VOL=$(adb shell cmd media_session volume --stream 3 --get | grep "volume is")
echo "$VOL" | grep -Eq "volume is ([0-9]+) in range \[0\.\.\1\]" && ok "volume 100" || bad "volume: $VOL | $(last_chat)"

run_command "1 minute baad settings kholo"
adb shell dumpsys alarm | grep -q $PKG && ok "schedule: alarm laga" || bad "schedule: alarm nahi laga | $(last_chat)"
adb shell input keyevent KEYCODE_HOME
sleep 80
front | grep -q com.android.settings && ok "schedule: background se app khula" || bad "scheduled open | front=$(front) | $(last_chat)"
adb shell am force-stop com.android.settings

adb shell am force-stop $PKG
adb shell am start -n $PKG/.MainActivity >/dev/null
sleep 5
adb shell am start-foreground-service -n $PKG/.WakeService >/dev/null
sleep 60
adb logcat -d -s JarvisWake:* | grep -q "model ready" && ok "wake word model load" || bad "wake model: $(adb logcat -d -s JarvisWake:* | tail -n 5 | tr '\r\n' ' ')"
adb shell dumpsys activity services $PKG/.WakeService | grep -q "isForeground=true" && ok "background service chalu" || bad "foreground service nahi"
adb shell input keyevent KEYCODE_HOME
sleep 10
adb shell dumpsys activity services $PKG/.WakeService | grep -q "isForeground=true" && ok "background mein bhi chalu" || bad "background mein band ho gayi"

# Pehli baar kholna (welcome), phir saare tab aur task dialog: crash to nahi?
tap_text() { # screen par is text wali cheez dabao
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb pull /sdcard/ui.xml /tmp/ui.xml >/dev/null 2>&1
  XY=$(python3 - "$1" <<'PY'
import re, sys
import xml.etree.ElementTree as ET
try:
    nodes = list(ET.parse("/tmp/ui.xml").iter("node"))
    want = sys.argv[1].lower()  # dialog ke button CAPITAL mein dikhte hain
    # pehle hoo-ba-hoo text (neeche wale tab), phir andar kahin bhi
    found = [n for n in nodes if n.get("text", "").split("\n")[-1].strip().lower() == want][-1:] \
        or [n for n in nodes if want in n.get("text", "").lower()][:1]
    for node in found:
        x1, y1, x2, y2 = map(int, re.findall(r"\d+", node.get("bounds")))
        print((x1 + x2) // 2, (y1 + y2) // 2)
except Exception:
    pass
PY
)
  [ -n "$XY" ] || return 1
  adb shell input tap $XY
  sleep 3
}

adb shell pm clear $PKG >/dev/null
adb shell settings put global window_animation_scale 0
adb shell mkdir -p /data/data/$PKG/shared_prefs
printf '%s\n' "<?xml version='1.0' encoding='utf-8' standalone='yes' ?>" '<map><boolean name="animation" value="false" /></map>' > /tmp/jarvis.xml
adb push /tmp/jarvis.xml /data/data/$PKG/shared_prefs/jarvis.xml >/dev/null
APPUID=$(adb shell stat -c %u /data/data/$PKG | tr -d '\r')
adb shell chown -R $APPUID:$APPUID /data/data/$PKG/shared_prefs
adb shell restorecon -R /data/data/$PKG/shared_prefs
adb shell am start -n $PKG/.MainActivity >/dev/null
sleep 6
tap_text "Aage" && ok "pehli baar: welcome" || bad "welcome dialog nahi mila"
for i in 1 2 3 4; do adb shell input keyevent KEYCODE_BACK; sleep 1; front | grep -q $PKG && break; done
adb shell pm grant $PKG android.permission.RECORD_AUDIO
adb shell pm grant $PKG android.permission.READ_CONTACTS
adb shell am start -n $PKG/.MainActivity >/dev/null
sleep 4
for tab in Chat Tasks Control Settings Home; do
  tap_text "$tab" && front | grep -q $PKG && ok "tab $tab" || bad "tab $tab"
done
tap_text "Tasks" && tap_text "Naya task" && ok "naya task dialog" || bad "naya task dialog"
adb shell input keyevent KEYCODE_BACK; sleep 2
tap_text "Naya trigger" && ok "trigger dialog" || bad "trigger dialog"
adb shell input keyevent KEYCODE_BACK; sleep 2
tap_text "Settings"
for i in 1 2 3 4 5 6 7 8; do adb shell input swipe 500 1500 500 300 200; sleep 1; done
front | grep -q $PKG && ok "settings poora scroll" || bad "settings scroll | front=$(front)"

CRASH=$(adb logcat -d | grep -A 18 "FATAL EXCEPTION" | head -n 40 | cut -c 20-220 | sed ':a;N;$!ba;s/\n/%0A/g')
if [ -n "$CRASH" ]; then
  echo "::error title=Crash::$CRASH"
  fail=1
else
  ok "koi crash nahi"
fi
echo "::notice title=Emulator test::$results"
exit $fail
