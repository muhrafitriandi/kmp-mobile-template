E=-Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.suppressErrors=EMULATOR
run() {
  git restore --source=$2 --staged --worktree -- . ':!trace'
  adb logcat -c || true
  echo "=== $1 scroll"; bash scripts/benchmark.sh scroll $E > r.log 2>&1; r=$?; echo "exit $r"
  grep -A10 "### Macro" r.log
  if [ $r != 0 ]; then
    tail -40 r.log
    find baselineprofile/build/outputs/androidTest-results -name '*.xml' -print0 | xargs -0 grep -h -A12 '<failure' | cut -c1-600 | head -40
    adb logcat -d -b crash | tail -40
  fi
}
run before cce590b768d1ba4c20d595e2dc19f9021dff7f24; run after 1188f55cc5cbf4b2bf20b1192c0b98e360b68725; run before cce590b768d1ba4c20d595e2dc19f9021dff7f24; run after 1188f55cc5cbf4b2bf20b1192c0b98e360b68725
