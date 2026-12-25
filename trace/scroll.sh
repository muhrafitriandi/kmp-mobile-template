#!/usr/bin/env bash
# Scroll the online article list over new rows, then over the same rows again; record frames, a system trace and samples.
P=com.yandey.kmplate.dev; APK=$1; TAG=$2
adb install -r -g "$APK" >/dev/null; adb shell pm clear $P >/dev/null
[ $TAG = compiled ] && adb shell cmd package compile -m speed -f $P
adb shell am start -W -n $P/com.yandey.kmplate.MainActivity | grep -E "TotalTime|Error"
sleep 15
tap() { for _ in 1 2 3 4 5; do adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; B=$(adb shell cat /sdcard/u.xml | tr '>' '\n' | grep -iE "(text|content-desc)=\"$1\"" | head -1 | grep -oE 'bounds="[^"]+"' | grep -oE '[0-9]+' | tr '\n' ' ')
  if [ -n "$B" ]; then set -- $B; adb shell input tap $((($1+$3)/2)) $((($2+$4)/2)); sleep 2; return 0; fi; sleep 3; done; echo "NOT FOUND: $1"; adb shell cat /sdcard/u.xml | grep -oE '(text|content-desc)="[^"]+"' | head -40; return 1; }
adb shell dumpsys package dexopt | grep -A4 "\[$P\]"
tap "More.*" && tap "Online paging sample"; sleep 10
read -r W H < <(adb shell wm size | grep -oE '[0-9]+x[0-9]+' | tail -1 | tr x ' ')
fling() { for _ in $(seq $2); do if [ $1 = down ]; then adb shell input swipe $((W/2)) $((H*3/4)) $((W/2)) $((H/4)) 120; else adb shell input swipe $((W/2)) $((H/4)) $((W/2)) $((H*3/4)) 120; fi; sleep 0.45; done; }
trace() { adb shell perfetto -o /data/misc/perfetto-traces/$1 -t ${2}s -b 64mb sched freq gfx view dalvik -a $P >/dev/null 2>&1 & }
phase() { echo "== $TAG $1"; adb shell dumpsys gfxinfo $P reset >/dev/null; trace $TAG-$1 14; sleep 1; fling $2 14; wait
  adb shell dumpsys gfxinfo $P | grep -E "Total frames|Janky frames:|(50|90|95|99)th percentile|Slow UI|Slow bitmap|Slow issue"
  adb exec-out cat /data/misc/perfetto-traces/$TAG-$1 > trace-$TAG-$1.pftrace; }
phase new down; adb exec-out screencap -p > $TAG.png
phase again up
phase again2 down
phase newer down
if [ $TAG = debug ]; then
  PID=$(adb shell pidof $P); adb shell am profile start --sampling 1000 $P /data/local/tmp/s.trace; fling down 10; adb shell am profile stop $P; sleep 5; adb exec-out cat /data/local/tmp/s.trace > samples.trace; ls -l samples.trace
fi
adb logcat -d -s StrictMode | grep -E "policy violation|at com.yandey|at coil3|at io.ktor" | sort | uniq -c | sort -rn | head -25
