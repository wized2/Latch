#!/usr/bin/env bash
set -eux
adb wait-for-device
sleep 2
adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
adb shell settings put global animator_duration_scale 0
APK=$(ls app/build/outputs/apk/beta/debug/*.apk | head -1)
adb install -r -t "$APK"
PKG=com.endroid.latch.beta.debug
ACT=com.endroid.latch.MainActivity
mkdir -p screenshots

shot() {
  adb exec-out screencap -p > "screenshots/$1.png"
}

# Tap the centre of the element with this content description, so layout changes don't break the run.
tap() {
  adb shell uiautomator dump /sdcard/ui.xml
  xy=$(adb shell cat /sdcard/ui.xml | tr '>' '\n' \
    | sed -n "s/.*content-desc=\"$1\".*bounds=\"\[\([0-9]*\),\([0-9]*\)\]\[\([0-9]*\),\([0-9]*\)\]\".*/\1 \2 \3 \4/p" \
    | head -1 | awk '{print int(($1+$3)/2), int(($2+$4)/2)}')
  test -n "$xy"
  adb shell input tap $xy
  sleep 3
}

adb shell am force-stop "$PKG" || true
adb shell am start -W -n "$PKG/$ACT"
sleep 8
shot 01_home
tap Settings
shot 02_settings
adb shell input swipe 540 1500 540 400 350
sleep 2
shot 03_settings_scrolled
adb shell input keyevent KEYCODE_BACK
sleep 2
shot 04_home_after_back
tap Add
shot 05_new_rule
adb shell input swipe 540 1500 540 400 350
sleep 2
shot 06_new_rule_scrolled
adb logcat -d -b crash > screenshots/crash.txt
ls -la screenshots
for f in screenshots/*.png; do test "$(stat -c%s "$f")" -gt 1000; done
test ! -s screenshots/crash.txt || { cat screenshots/crash.txt; exit 1; }
