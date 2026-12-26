P=com.yandey.kmplate; APP=$P.dev; F=composeApp/src/androidMain/kotlin/com/yandey/kmplate/appearance/SystemBarsFollowTheme.android.kt
xml() { find composeApp/build/outputs/androidTest-results -name '*.xml' -print0 | xargs -0 grep -hE -A3 '<testsuite |<failure' | cut -c1-700 | head -30; }
run() { ./gradlew :composeApp:connectedAndroidDeviceTest -Pandroid.testInstrumentationRunnerArguments.class=$1 > a.log 2>&1; r=$?; tail -4 a.log; xml; return $r; }
cp $F new.kt; git show 9d1818a:$F > $F; run $P.appearance.SystemBarsFollowThemeTest; O=$?; echo "BEFORE=$O"; cp new.kt $F
run $P.appearance.SystemBarsFollowThemeTest,$P.locale.AppLanguageTest,$P.AppUiTest; A=$?; echo "AFTER=$A"
dump() { for _ in 1 2 3 4; do adb shell uiautomator dump /sdcard/u.xml > /dev/null 2>&1 && break; sleep 2; done; adb shell cat /sdcard/u.xml | tr '>' '\n'; }
texts() { dump | grep -oE '(text|content-desc)="[^"]+"' | tr '\n' ' ' | cut -c1-300; echo; }
tap() { b=$(dump | grep -E "(text|content-desc)=\"$1\"" | head -1 | grep -oE 'bounds="[^"]+"' | grep -oE '[0-9]+' | tr '\n' ' '); set -- $b; [ -n "$4" ] && adb shell input tap $((($1+$3)/2)) $((($2+$4)/2)); sleep 3; }
start() { adb shell am start -W -n "$APP/$P.MainActivity" > /dev/null; sleep 12; }

bars() { adb shell dumpsys window | tr -d '\r' | awk -v a="$APP/$P.MainActivity" '/Window #[0-9]+ Window/{on=index($0,a)} on' | grep -oE 'apr=[A-Z_ ]+|sysui=0x[0-9a-f]+|vsysui=[A-Z_ ]+' | sort -u | tr '\n' ' '; }
pixel() { adb exec-out screencap -p > s.png; python3 - <<'PY'
import subprocess
d=subprocess.run(['ffmpeg','-v','error','-i','s.png','-vf','format=gray','-f','rawvideo','-'],capture_output=True).stdout
w,h=map(int,subprocess.run(['ffprobe','-v','error','-show_entries','stream=width,height','-of','csv=p=0','s.png'],capture_output=True,text=True).stdout.strip().split(','))
row=lambda y:sorted(d[y*w:(y+1)*w])
print('bar',row(h-30)[w//2],'brightest icon',max(max(d[y*w:(y+1)*w]) for y in range(h-140,h-5)),'status brightest',max(max(d[y*w:(y+1)*w]) for y in range(10,90)),end=' ')
PY
}
look() { echo "BARS $1 $2: $(pixel) $(bars)"; }
adb shell cmd overlay enable com.android.internal.systemui.navbar.threebutton 2>/dev/null; adb shell cmd uimode night no
for b in old new; do
  adb uninstall $APP > /dev/null 2>&1
  if [ $b = old ]; then adb install -r ../old.apk; else adb install -r "$(find androidApp/build/outputs/apk/dev/debug -name '*.apk' | head -1)"; fi
  start; tap "More options"; tap "Settings"; tap "Dark"; look $b dark
  tap "App language"; tap "Bahasa Indonesia"; look $b indonesian
  tap "Bahasa aplikasi"; tap "English"; look $b english
  tap "Light"; look $b light
done
echo "RESULT before=$O after=$A"; [ $O != 0 ] && [ $A = 0 ]
