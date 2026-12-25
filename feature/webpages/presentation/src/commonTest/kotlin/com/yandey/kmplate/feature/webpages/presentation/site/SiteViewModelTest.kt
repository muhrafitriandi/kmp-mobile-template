package com.yandey.kmplate.feature.webpages.presentation.site

import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.platform.ExternalActionError
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.testing.platform.FakeExternalActions
import com.yandey.kmplate.core.testing.viewmodel.runViewModelTest
import com.yandey.kmplate.core.testing.viewmodel.test
import com.yandey.kmplate.core.webview.WebSites
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlin.test.Test

class SiteViewModelTest {
    private val externalActions = FakeExternalActions()
    private val messages = UserMessageController()

    private fun viewModel(allowedSites: String = "kotlinlang.org") = SiteViewModel(WebSites.parse(allowedSites), externalActions, messages)

    @Test
    fun theSite_isShown_whenTheEnvironmentAllowsIt() = runViewModelTest {
        viewModel().state.value.address?.url shouldBe SITE_URL
    }

    @Test
    fun theSite_isNotShown_whenTheEnvironmentDoesntNameIt() = runViewModelTest {
        listOf("none", "help.example.com").forEach { viewModel(allowedSites = it).state.value.address.shouldBeNull() }
    }

    @Test
    fun aLinkThatLeavesTheSite_opensInTheBrowser() = runViewModelTest {
        viewModel().onEvent(SiteUiEvent.ExternalLinkClicked("https://github.com/JetBrains"))

        externalActions.calls shouldBe listOf("openUrl https://github.com/JetBrains")
    }

    @Test
    fun aLinkNothingCanOpen_isAMessage() = runViewModelTest {
        externalActions.nextResult = Result.Failure(ExternalActionError.NoHandler)

        viewModel().onEvent(SiteUiEvent.ExternalLinkClicked("https://github.com/"))

        messages.current.first { it != null }
    }

    @Test
    fun back_leaves() = runViewModelTest {
        val vm = viewModel()

        vm.test {
            vm.onEvent(SiteUiEvent.BackClicked)
            effects.awaitItem() shouldBe SiteUiEffect.GoBack
        }
    }
}