#!/usr/bin/env bash
# Temporary: one fresh start and three later ones per build; prints the probe's log lines.
P=com.yandey.kmplate.dev
adb shell settings put global window_animation_scale 1
adb shell settings put global animator_duration_scale 1
for kind in debug release; do
  apk=$(find androidApp/build/outputs/apk/dev/$kind -name '*.apk' | head -1)
  adb uninstall $P > /dev/null 2>&1
  adb install -r "$apk" | tail -1
  for run in fresh later1 later2 later3; do
    adb shell am force-stop $P; sleep 3; adb logcat -c
    adb shell am start -W -n $P/com.yandey.kmplate.MainActivity | grep -i "TotalTime"
    sleep 19
    echo "##### $kind $run"
    adb logcat -d -v time | grep "PROBE\|Displayed.*kmplate" | grep -v "System.out.*PROBE applied.*XX" | cut -c7-210
  done
done
