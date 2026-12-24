package com.yandey.kmplate.core.presentation.error

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.ErrorNotice
import com.yandey.kmplate.core.designsystem.component.ButtonStyle
import com.yandey.kmplate.core.presentation.generated.resources.Res
import com.yandey.kmplate.core.presentation.generated.resources.common_close
import com.yandey.kmplate.core.presentation.generated.resources.common_open
import com.yandey.kmplate.core.presentation.generated.resources.common_retry
import com.yandey.kmplate.core.presentation.sheet.SheetButton
import com.yandey.kmplate.core.presentation.sheet.SheetIcon
import com.yandey.kmplate.core.presentation.sheet.SheetImage
import com.yandey.kmplate.core.presentation.sheet.SheetMessage
import com.yandey.kmplate.core.presentation.text.UiText

/** What the user asked for on an error: [Retry] the failed call, or nothing more ([Closed]). */
enum class ErrorDecision { Retry, Closed }

/**
 * Shows the failure of something the user asked for, over the screen's content. An error the backend wrote a notice for
 * ([DataError.Api.notice]) becomes a sheet with its texts and buttons; any other error is the usual short message. Bound by
 * the app, which knows how to open a page or a deep link.
 */
interface ErrorPresenter {
    /** Shows [error]. For a sheet it suspends until the user closes it and says whether to run the call again; a message returns [ErrorDecision.Closed] at once. */
    suspend fun show(error: DataError): ErrorDecision
}

/** The sheet for this notice, with the app's text for whatever the backend left out: [fallbackTitle], and each button's label. */
fun ErrorNotice.toSheetMessage(fallbackTitle: UiText): SheetMessage = SheetMessage(
    title = title?.let(UiText::Dynamic) ?: fallbackTitle,
    description = description?.let(UiText::Dynamic),
    image = imageUrl?.let { SheetImage.Url(it, fallback = SheetIcon.Error) } ?: SheetImage.Icon(SheetIcon.Error),
    primary = (primary ?: CloseButton).toSheetButton(ButtonStyle.Filled),
    secondary = secondary?.toSheetButton(ButtonStyle.Text),
)

/** The button used when the backend sent none: every sheet can be closed with a button. */
internal val CloseButton = ErrorNotice.Button(label = null, action = ErrorNotice.Action.Dismiss)

private fun ErrorNotice.Button.toSheetButton(style: ButtonStyle) = SheetButton(text = label?.let(UiText::Dynamic) ?: action.label(), style = style)

private fun ErrorNotice.Action.label(): UiText = UiText.Resource(
    when (this) {
        ErrorNotice.Action.Dismiss -> Res.string.common_close
        ErrorNotice.Action.Retry -> Res.string.common_retry
        is ErrorNotice.Action.OpenUrl, is ErrorNotice.Action.OpenLink -> Res.string.common_open
    },
)