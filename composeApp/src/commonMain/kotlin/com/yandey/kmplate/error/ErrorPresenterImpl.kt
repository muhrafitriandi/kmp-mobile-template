package com.yandey.kmplate.error

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.ErrorNotice
import com.yandey.kmplate.core.common.result.onFailure
import com.yandey.kmplate.core.navigation.deeplink.DeepLinkInbox
import com.yandey.kmplate.core.platform.ExternalActions
import com.yandey.kmplate.core.presentation.error.ErrorDecision
import com.yandey.kmplate.core.presentation.error.ErrorPresenter
import com.yandey.kmplate.core.presentation.error.toMessage
import com.yandey.kmplate.core.presentation.error.toSheetMessage
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.sheet.SheetController
import com.yandey.kmplate.core.presentation.sheet.SheetResult
import org.koin.core.annotation.Single

/** The app's [ErrorPresenter]: pages open through [ExternalActions] and deep links through the parsers, which both refuse what they don't know. */
@Single
internal class ErrorPresenterImpl(
    private val messages: UserMessageController,
    private val sheets: SheetController,
    private val externalActions: ExternalActions,
    private val deepLinks: DeepLinkInbox,
) : ErrorPresenter {
    override suspend fun show(error: DataError): ErrorDecision {
        val notice = (error as? DataError.Api)?.notice
        if (notice == null) {
            messages.post(error.toMessage())
            return ErrorDecision.Closed
        }
        val action = when (sheets.show(notice.toSheetMessage(fallbackTitle = error.toMessage()))) {
            SheetResult.Primary -> notice.primary?.action
            SheetResult.Secondary -> notice.secondary?.action
            SheetResult.Dismissed -> null
        }
        return run(action)
    }

    private fun run(action: ErrorNotice.Action?): ErrorDecision {
        when (action) {
            ErrorNotice.Action.Retry -> return ErrorDecision.Retry
            is ErrorNotice.Action.OpenUrl -> externalActions.openUrl(action.url).onFailure { messages.post(DataError.Network.UNKNOWN.toMessage()) }
            is ErrorNotice.Action.OpenLink -> deepLinks.open(action.link)
            ErrorNotice.Action.Dismiss, null -> Unit
        }
        return ErrorDecision.Closed
    }
}