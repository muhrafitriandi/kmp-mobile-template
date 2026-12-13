package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.yandey.kmplate.core.designsystem.generated.resources.Res
import com.yandey.kmplate.core.designsystem.generated.resources.cd_dismiss
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/**
 * Color overrides for [MessageBar]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property containerColor The container color.
 * @property contentColor The content color.
 * @property actionColor The action color.
 */
@Immutable
public data class MessageBarColors(
    val containerColor: Color = Color.Unspecified,
    val contentColor: Color = Color.Unspecified,
    val actionColor: Color = Color.Unspecified,
)

/** Default values for [MessageBar]. */
public object MessageBarDefaults {
    /** [MessageBarColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    public fun colors(
        containerColor: Color = Color.Unspecified,
        contentColor: Color = Color.Unspecified,
        actionColor: Color = Color.Unspecified,
    ): MessageBarColors = MessageBarColors(containerColor, contentColor, actionColor)
}

/**
 * A short message about something that just happened, with an optional action (M3 Snackbar). It only draws the bar:
 * show it from the screen's `SnackbarHost(hostState) { data -> MessageBar(message = data.visuals.message,
 * actionLabel = data.visuals.actionLabel, onActionClick = data::performAction, onDismiss = data::dismiss, …) }`.
 */
@Composable
public fun MessageBar(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: () -> Unit = {},
    withDismissAction: Boolean = false,
    onDismiss: () -> Unit = {},
    actionOnNewLine: Boolean = false,
    colors: MessageBarColors = MessageBarDefaults.colors(),
    textStyle: TextStyle? = null,
    shape: Shape? = null,
) {
    val content = colors.contentColor.takeOrElse { SnackbarDefaults.contentColor }
    val actionColor = colors.actionColor.takeOrElse { SnackbarDefaults.actionColor }
    Snackbar(
        modifier = modifier,
        action = actionLabel?.let { { TextButton(onClick = onActionClick) { Text(it, color = actionColor) } } },
        dismissAction = if (withDismissAction) {
            { IconButton(onClick = onDismiss) { Icon(AppIcons.Close, contentDescription = stringResource(Res.string.cd_dismiss)) } }
        } else {
            null
        },
        actionOnNewLine = actionOnNewLine,
        shape = shape ?: SnackbarDefaults.shape,
        containerColor = colors.containerColor.takeOrElse { SnackbarDefaults.color },
        contentColor = content,
        actionContentColor = actionColor,
        dismissActionContentColor = content,
    ) { Text(message, style = textStyle ?: MaterialTheme.typography.bodyMedium) }
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun MessageBarStatesPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        MessageBar(message = "Trip saved")
        MessageBar(message = "Trip deleted", actionLabel = "Undo")
        MessageBar(message = "No connection", actionLabel = "Retry", withDismissAction = true)
        MessageBar(
            message = "Your booking was moved to the waitlist because the trip is full right now.",
            actionLabel = "View waitlist",
            actionOnNewLine = true,
        )
    }
}