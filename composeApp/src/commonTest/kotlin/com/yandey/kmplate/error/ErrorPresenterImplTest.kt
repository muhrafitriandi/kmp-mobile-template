package com.yandey.kmplate.error

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.ErrorNotice
import com.yandey.kmplate.core.navigation.deeplink.DeepLinkInbox
import com.yandey.kmplate.core.presentation.error.ErrorDecision
import com.yandey.kmplate.core.presentation.error.toMessage
import com.yandey.kmplate.core.presentation.message.UserMessage
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.sheet.SheetController
import com.yandey.kmplate.core.presentation.sheet.SheetResult
import com.yandey.kmplate.core.testing.platform.FakeExternalActions
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class ErrorPresenterImplTest {
    private val messages = UserMessageController()
    private val sheets = SheetController()
    private val externalActions = FakeExternalActions()
    private val deepLinks = DeepLinkInbox()
    private val presenter = ErrorPresenterImpl(messages, sheets, externalActions, deepLinks)

    private fun error(primary: ErrorNotice.Action, secondary: ErrorNotice.Action? = null) = DataError.Api(
        code = "PAUSED",
        notice = ErrorNotice(title = "Paused", primary = ErrorNotice.Button("Go", primary), secondary = secondary?.let { ErrorNotice.Button("Other", it) }),
    )

    /** Shows [error] and answers its sheet with [result]. */
    private suspend fun decide(error: DataError, result: SheetResult): ErrorDecision = coroutineScope {
        val decision = async { presenter.show(error) }
        sheets.onResult(sheets.current.filterNotNull().first(), result)
        decision.await()
    }

    @Test
    fun anErrorWithoutANotice_isAMessage_andNoSheet() = runTest {
        presenter.show(DataError.Network.NO_INTERNET) shouldBe ErrorDecision.Closed

        messages.current.first() shouldBe UserMessage(DataError.Network.NO_INTERNET.toMessage())
        sheets.current.first() shouldBe null
    }

    @Test
    fun onlyTheRetryButton_asksToRunTheCallAgain() = runTest {
        val error = error(primary = ErrorNotice.Action.Dismiss, secondary = ErrorNotice.Action.Retry)

        decide(error, SheetResult.Secondary) shouldBe ErrorDecision.Retry
        decide(error, SheetResult.Primary) shouldBe ErrorDecision.Closed
        decide(error, SheetResult.Dismissed) shouldBe ErrorDecision.Closed
    }

    @Test
    fun aPage_opensOutsideTheApp_andADeepLinkGoesToTheParsers() = runTest {
        decide(error(primary = ErrorNotice.Action.OpenUrl("https://status.example.com")), SheetResult.Primary)
        decide(error(primary = ErrorNotice.Action.Dismiss, secondary = ErrorNotice.Action.OpenLink("kmplate://articles/7")), SheetResult.Secondary)

        externalActions.calls shouldBe listOf("openUrl https://status.example.com")
        deepLinks.links.first() shouldBe "kmplate://articles/7"
        messages.current.first() shouldBe null
    }

    @Test
    fun aPageTheAppMayNotOpen_isAMessage() = runTest {
        decide(error(primary = ErrorNotice.Action.OpenUrl("file:///data/secret")), SheetResult.Primary) shouldBe ErrorDecision.Closed

        messages.current.first() shouldBe UserMessage(DataError.Network.UNKNOWN.toMessage())
    }
}