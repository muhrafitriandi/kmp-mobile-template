#!/usr/bin/env bash
set -u
mkdir -p measure
apk=$(find androidApp/build/outputs/apk -name '*dev*debug*.apk' | head -1)
adb install -r "$apk"
pkg=$(adb shell pm list packages | tr -d '\r' | sed -n 's/^package://p' | grep -i yandey | head -1)
echo "package $pkg"
adb shell settings get global animator_duration_scale
for i in 1 2 3 4 5; do
  adb shell am force-stop "$pkg"; sleep 3; adb logcat -c
  if [ $i = 1 ] || [ $i = 2 ]; then adb shell screenrecord --time-limit 10 /sdcard/run$i.mp4 & sleep 1; fi
  adb shell am start -W -n "$pkg/com.yandey.kmplate.MainActivity" | grep Time
  sleep 10
  adb logcat -d -v epoch | grep -E "M4802|Displayed|Choreographer|Skipped" > measure/run$i.log
  echo "=== run $i"
  grep -v "shimmerDraw\|rowDraw" measure/run$i.log | cut -c1-160
  echo "shimmer frames:"; grep shimmerDraw measure/run$i.log | awk '{t=$1; sub(/.*p=/,""); if ($0!=last) {print t, $0; last=$0}}' | head -60
  echo "first row drawn:"; grep rowDraw measure/run$i.log | head -1
done
adb pull /sdcard/run1.mp4 measure/ ; adb pull /sdcard/run2.mp4 measure/ ; true
