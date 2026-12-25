E=-Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.suppressErrors=EMULATOR
run() { echo "=== $1 $2"; bash scripts/benchmark.sh $2 $E > r.log 2>&1; echo "exit $?"; grep -A12 "### Macro" r.log || tail -60 r.log; }
run after startup
run after scroll
git checkout -q 0ec70cd2024b724de953cecd7888de7f26ae6d45 -- core/security/src/commonMain core/security/src/androidMain
run before startup
