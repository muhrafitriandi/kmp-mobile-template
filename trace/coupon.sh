./gradlew :core:designsystem:connectedAndroidDeviceTest -Pandroid.testInstrumentationRunnerArguments.class=com.yandey.kmplate.core.designsystem.component.LargeTextUiTest,com.yandey.kmplate.core.designsystem.component.UserSettingsUiTest,com.yandey.kmplate.core.designsystem.component.PreviewUiTest > a.log 2>&1
tail -5 a.log
find core/designsystem/build/outputs/androidTest-results -name '*.xml' -print0 | xargs -0 grep -hE -A3 '<testsuite |<failure' | cut -c1-6000 | head -40
