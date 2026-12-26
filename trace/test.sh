T="./gradlew :core:designsystem:connectedAndroidDeviceTest -Pandroid.testInstrumentationRunnerArguments.class=com.yandey.kmplate.core.designsystem.theme.ThemeSwitchUiTest"
show() { find core/designsystem/build/outputs/androidTest-results -name '*.xml' -print0 | xargs -0 grep -hE -A8 '<testsuite |<failure' | cut -c1-1800 | head -40; }
echo "=== with the fix"; $T > a.log 2>&1; A=$?; tail -5 a.log; show
sed -i 's/themeMotion(look = dark to dynamicColor)/androidx.compose.material3.MotionScheme.expressive()/' core/designsystem/src/commonMain/kotlin/com/yandey/kmplate/core/designsystem/theme/AppTheme.kt; git diff --stat
echo "=== without the fix"; $T --rerun > b.log 2>&1; B=$?; tail -5 b.log; show
echo "RESULT with=$A without=$B"; [ $A = 0 ] && [ $B != 0 ]
