T="./gradlew :composeApp:connectedAndroidDeviceTest -Pandroid.testInstrumentationRunnerArguments.class=com.yandey.kmplate.di.KoinGraphTest"
show() { find composeApp/build/outputs/androidTest-results -name '*.xml' -print0 | xargs -0 grep -hE -A8 '<testsuite |<failure' | cut -c1-1800 | head -60; }
echo "=== with the fix"; $T > a.log 2>&1; A=$?; tail -5 a.log; show
git checkout -q 0ec70cd2024b724de953cecd7888de7f26ae6d45 -- core/security/src/commonMain core/security/src/androidMain
echo "=== without the fix"; $T --rerun > b.log 2>&1; B=$?; tail -5 b.log; show
echo "RESULT with=$A without=$B"; [ $A = 0 ] && [ $B != 0 ]
