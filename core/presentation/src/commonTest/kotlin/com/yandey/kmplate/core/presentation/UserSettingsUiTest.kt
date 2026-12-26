package com.yandey.kmplate.core.presentation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.presentation.form.FormFieldsCheckingPreview
import com.yandey.kmplate.core.presentation.form.FormFieldsErrorPreview
import com.yandey.kmplate.core.presentation.form.FormFieldsUnavailablePreview
import com.yandey.kmplate.core.presentation.form.FormFieldsValidPreview
import com.yandey.kmplate.core.presentation.image.RemoteImageMissingPreview
import com.yandey.kmplate.core.presentation.paging.PagedLazyColumnEndPreview
import com.yandey.kmplate.core.presentation.paging.PagedLazyColumnErrorPreview
import com.yandey.kmplate.core.presentation.paging.PagedLazyColumnLoadingMorePreview
import com.yandey.kmplate.core.presentation.state.StatefulContentContentPreview
import com.yandey.kmplate.core.presentation.state.StatefulContentEmptyPreview
import com.yandey.kmplate.core.presentation.state.StatefulContentErrorPreview
import com.yandey.kmplate.core.presentation.state.StatefulContentLoadingPreview
import com.yandey.kmplate.core.testing.ui.checkInEveryUserSetting
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import kotlin.test.Test

/** The shared screen pieces with users' settings. On a device and the iOS simulator (`*UiTest` never runs on the host JVM). */
@OptIn(ExperimentalTestApi::class)
class UserSettingsUiTest {
    @Test
    fun sharedPieces_workWithEverySetting() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        checkInEveryUserSetting(scrolls = true) {
            sample("Form fields error") { FormFieldsErrorPreview() }
            sample("Form fields checking") { FormFieldsCheckingPreview() }
            sample("Form fields unavailable") { FormFieldsUnavailablePreview() }
            sample("Form fields valid") { FormFieldsValidPreview() }
            sample("Remote image missing") { RemoteImageMissingPreview() }
            sample("Paged lazy column loading more") { PagedLazyColumnLoadingMorePreview() }
            sample("Paged lazy column error") { PagedLazyColumnErrorPreview() }
            sample("Paged lazy column end") { PagedLazyColumnEndPreview() }
            sample("Stateful content loading") { StatefulContentLoadingPreview() }
            sample("Stateful content content") { StatefulContentContentPreview() }
            sample("Stateful content empty") { StatefulContentEmptyPreview() }
            sample("Stateful content error") { StatefulContentErrorPreview() }
        }
    }
}