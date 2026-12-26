P=com.yandey.kmplate; APP=$P.dev
./gradlew :composeApp:connectedAndroidDeviceTest -Pandroid.testInstrumentationRunnerArguments.class=$P.locale.AppLanguageTest,$P.AppUiTest > a.log 2>&1; A=$?; tail -5 a.log
find composeApp/build/outputs/androidTest-results -name '*.xml' -print0 | xargs -0 grep -hE -A8 '<testsuite |<failure' | cut -c1-1800 | head -60
dump() { for _ in 1 2 3 4; do adb shell uiautomator dump /sdcard/u.xml > /dev/null 2>&1 && break; sleep 2; done; adb shell cat /sdcard/u.xml | tr '>' '\n'; }
texts() { dump | grep -oE '(text|content-desc)="[^"]+"' | tr '\n' ' ' | cut -c1-300; echo; }
tap() { b=$(dump | grep -E "(text|content-desc)=\"$1\"" | head -1 | grep -oE 'bounds="[^"]+"' | grep -oE '[0-9]+' | tr '\n' ' '); set -- $b; [ -n "$4" ] && adb shell input tap $((($1+$3)/2)) $((($2+$4)/2)); sleep 3; }
start() { adb shell am start -W -n "$APP/$P.MainActivity" > /dev/null; sleep 12; }
# Records the taps on a language and counts the frames that are black, status bar and all.
record() { # name, language
  adb shell screenrecord --time-limit 25 /sdcard/r.mp4 & r=$!; sleep 2; tap "$2"; sleep 2; wait $r; adb pull /sdcard/r.mp4 "$1.mp4" > /dev/null
  ffmpeg -v error -i "$1.mp4" -vf "scale=36:80,format=gray" -f rawvideo "$1.raw"
  python3 -c "
d=open('$1.raw','rb').read(); n=36*80; m=[sum(d[i:i+n])/n for i in range(0,len(d)-n+1,n)]
print('FRAMES $1', len(m), 'black', sum(x<12 for x in m), 'darkest', round(min(m)))"; }
switch() { # name of the build
  start; tap "More options"; tap "Settings"; tap "App language"; record "$1-to-id" "Bahasa Indonesia"; texts > "$1.txt"; cat "$1.txt"
  tap "Bahasa aplikasi"; record "$1-to-en" "English"; texts > "$1-en.txt"; cat "$1-en.txt"; }
adb uninstall $APP > /dev/null 2>&1; adb install -r ../old.apk; switch old
adb uninstall $APP; adb install -r "$(find androidApp/build/outputs/apk/dev/debug -name '*.apk' | head -1)"; switch new
tap "App language"; tap "Bahasa Indonesia"; adb shell am force-stop "$APP"; start; echo "== restarted"; texts > again.txt; cat again.txt
grep -q "Tampilan" new.txt; B=$?; grep -q "Appearance" new-en.txt; D=$?; grep -q "Opsi lainnya\|Cari artikel" again.txt; C=$?
echo "RESULT tests=$A toId=$B toEn=$D restarted=$C"; [ "$A$B$D$C" = 0000 ]
