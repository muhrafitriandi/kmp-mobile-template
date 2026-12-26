P=com.yandey.kmplate; K=",$P.di.KoinGraphTest"; [ "$(adb shell getprop ro.build.version.sdk | tr -d "\r")" -lt 28 ] && K=""
./gradlew :composeApp:connectedAndroidDeviceTest -Pandroid.testInstrumentationRunnerArguments.class=$P.locale.AppLanguageTest$K > a.log 2>&1; A=$?; tail -5 a.log
find composeApp/build/outputs/androidTest-results -name '*.xml' -print0 | xargs -0 grep -hE -A8 '<testsuite |<failure' | cut -c1-1800 | head -60
# The real app, driven like a user.
adb install -r "$(find androidApp/build/outputs/apk/dev/debug -name '*.apk' | head -1)"
APP=$(adb shell pm list packages | tr -d '\r' | sed -n 's/package:\(com.yandey.kmplate[^ ]*\)/\1/p' | grep -v test | head -1)
dump() { for _ in 1 2 3 4; do adb shell uiautomator dump /sdcard/u.xml > /dev/null 2>&1 && break; sleep 2; done; adb shell cat /sdcard/u.xml | tr '>' '\n'; }
texts() { dump | grep -oE '(text|content-desc)="[^"]+"' | tr '\n' ' '; echo; }
tap() { b=$(dump | grep -E "(text|content-desc)=\"$1\"" | head -1 | grep -oE 'bounds="[^"]+"' | grep -oE '[0-9]+' | tr '\n' ' '); set -- $b; [ -n "$4" ] && adb shell input tap $((($1+$3)/2)) $((($2+$4)/2)); sleep 3; }
start() { adb shell am start -W -n "$APP/com.yandey.kmplate.MainActivity" | tail -3; sleep 12; }
echo "app: $APP"; start
echo "== start"; texts
tap "More options"; tap "Settings"; echo "== settings"; texts
tap "App language"; echo "== list"; texts
tap "Bahasa Indonesia"; sleep 3; echo "== picked"; texts > picked.txt; cat picked.txt
adb shell am force-stop "$APP"; start; echo "== restarted"; texts > again.txt; cat again.txt
adb logcat -d | grep -E "StrictMode|AndroidRuntime: FATAL" | grep -iE "yandey|FATAL|policy=" | head -20
grep -q "Tampilan" picked.txt; B=$?; grep -q "Opsi lainnya" again.txt; C=$?
echo "RESULT tests=$A picked=$B restarted=$C"; [ "$A$B$C" = 000 ]
