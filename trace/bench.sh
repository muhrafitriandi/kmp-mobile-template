E=-Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.suppressErrors=EMULATOR
BEFORE=0ec70cd2024b724de953cecd7888de7f26ae6d45
AFTER=$(git rev-parse HEAD)
run() {
  git checkout -q $2 -- core/security/src/commonMain core/security/src/androidMain
  adb logcat -c || true
  echo "=== $1 startup"; bash scripts/benchmark.sh startup $E > r.log 2>&1; r=$?; echo "exit $r"
  grep -A8 "### Macro" r.log
  if [ $r != 0 ]; then
    find baselineprofile/build/outputs/androidTest-results -name '*.xml' -print0 | xargs -0 grep -h -A12 '<failure' | cut -c1-600 | head -40
    adb logcat -d -b crash | tail -40
  fi
}
run warm-up $AFTER; run before $BEFORE; run after $AFTER; run before $BEFORE; run after $AFTER
