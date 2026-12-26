F=core/designsystem/src/commonMain/kotlin/com/yandey/kmplate/core/designsystem/component/TextFit.kt; T=com.yandey.kmplate.core.designsystem
xml() { find core/designsystem/build/outputs/androidTest-results feature/settings/presentation/build/outputs/androidTest-results -name '*.xml' -print0 | xargs -0 grep -hE -A2 '<testsuite |<failure' | cut -c1-400 | head -40; }
ds() { ./gradlew :core:designsystem:connectedAndroidDeviceTest -Pandroid.testInstrumentationRunnerArguments.class=$1 > a.log 2>&1; }
st() { ./gradlew :feature:settings:presentation:connectedAndroidDeviceTest > b.log 2>&1; }
cp $F new.kt; git show 6f764cd:$F > $F
ds $T.component.LargeTextUiTest; O1=$?; st; O2=$?; xml; echo "BEFORE=$O1 $O2"; cp new.kt $F
ds $T.component.LargeTextUiTest,$T.component.ButtonsUiTest,$T.component.NavigationUiTest,$T.component.CustomDisplayUiTest,$T.component.UserSettingsUiTest,$T.theme.ThemeSwitchUiTest; A1=$?; st; A2=$?; tail -5 a.log b.log; xml
echo "RESULT before=$O1 $O2 after=$A1 $A2"; [ $O1 != 0 ] && [ $O2 != 0 ] && [ $A1 = 0 ] && [ $A2 = 0 ]
