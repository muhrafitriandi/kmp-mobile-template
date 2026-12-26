D=core/designsystem/src/commonMain/kotlin/com/yandey/kmplate/core/designsystem/component; T=com.yandey.kmplate.core.designsystem.component
run() { ./gradlew :core:designsystem:connectedAndroidDeviceTest -Pandroid.testInstrumentationRunnerArguments.class=$1 > a.log 2>&1; r=$?; tail -4 a.log; find core/designsystem/build/outputs/androidTest-results -name '*.xml' -print0 | xargs -0 grep -hE -A2 '<testsuite |<testcase|<failure' | cut -c1-400 | head -40; return $r; }
mkdir k; for f in SegmentedControl BottomNavBar StepIndicator; do cp $D/$f.kt k/; git show e7f0bd5:$D/$f.kt > $D/$f.kt; done
run $T.LargeTextUiTest; O=$?; echo "BEFORE=$O"; cp k/*.kt $D/
run $T.LargeTextUiTest,$T.ButtonsUiTest,$T.NavigationUiTest,$T.UserSettingsUiTest; A=$?; echo "RESULT before=$O after=$A"; [ $O != 0 ] && [ $A = 0 ]
