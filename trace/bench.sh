E=-Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.suppressErrors=EMULATOR
run() {
  git restore --source=$2 --staged --worktree -- . ':!trace'
  adb logcat -c || true
  echo "=== $1 scroll"; bash scripts/benchmark.sh scroll $E > r.log 2>&1; r=$?; echo "exit $r"
  grep -A10 "### Macro" r.log
  p=$(adb shell pm list packages | tr -d '\r' | sed 's/package://' | grep yandey.kmplate | grep -v baselineprofile | head -1)
  adb shell monkey -p "$p" -c android.intent.category.LAUNCHER 1 > /dev/null 2>&1; sleep 25
  adb exec-out screencap -p > shot.png; python3 -c "from PIL import Image; Image.open('shot.png').convert('RGB').resize((270, 585)).save('shot.jpg', quality=45)"
  echo "SHOT-$1 $p"; base64 -w 0 shot.jpg; echo; echo "SHOT-END"
  if [ $r != 0 ]; then tail -40 r.log; adb logcat -d -b crash | tail -40; fi
}
for i in 1 2; do run before cce590b768d1ba4c20d595e2dc19f9021dff7f24; run setup 6a8b0be699de88c6aeaaf7b052db43829f06ab9c; run after b505ae923d383ff759e97daf7cc46d6d37a262f7; done
