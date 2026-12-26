P=com.yandey.kmplate.core.designsystem
T="./gradlew :core:designsystem:connectedAndroidDeviceTest -Pandroid.testInstrumentationRunnerArguments.class="
show() { find core/designsystem/build/outputs/androidTest-results -name '*.xml' -print0 | xargs -0 grep -hE -A4 '<testsuite |<failure' | cut -c1-900 | head -60; }
echo "=== with the fix"; ${T}$P.theme.ThemeSwitchUiTest,$P.component.NavigationUiTest,$P.component.ContainmentUiTest,$P.component.SelectionUiTest,$P.component.TextInputsUiTest,$P.component.UserSettingsUiTest > a.log 2>&1; A=$?; tail -5 a.log; show
git checkout -q d231546 -- core/designsystem/src/commonMain; git status --short | head
echo "=== with the first fix only"; ${T}$P.theme.ThemeSwitchUiTest --rerun > b.log 2>&1; B=$?; tail -5 b.log; show
echo "RESULT with=$A firstfix=$B"; [ $A = 0 ] && [ $B != 0 ]
