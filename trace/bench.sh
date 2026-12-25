E=-Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.suppressErrors=EMULATOR
run() {
  F=composeApp/src/commonMain/kotlin/com/yandey/kmplate/image/AppImages.kt
  git checkout -q HEAD -- $F; sed -i "s/crossfade(true)/crossfade($2)/" $F; grep crossfade\( $F
  adb logcat -c || true
  echo "=== $1 scroll"; bash scripts/benchmark.sh scroll $E > r.log 2>&1; r=$?; echo "exit $r"
  grep -A10 "### Macro" r.log
  if [ $r != 0 ]; then
    tail -40 r.log
    find baselineprofile/build/outputs/androidTest-results -name '*.xml' -print0 | xargs -0 grep -h -A12 '<failure' | cut -c1-600 | head -40
    adb logcat -d -b crash | tail -40
  fi
}
run fade true; run no-fade false; run fade true; run no-fade false
