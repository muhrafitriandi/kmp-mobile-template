package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme

/**
 * Color overrides for [ConfirmDialog]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property containerColor The container color.
 * @property titleColor The title color.
 * @property textColor The text color.
 */
@Immutable
data class ConfirmDialogColors(
    val containerColor: Color = Color.Unspecified,
    val titleColor: Color = Color.Unspecified,
    val textColor: Color = Color.Unspecified,
)

/** Default values for [ConfirmDialog]. */
object ConfirmDialogDefaults {
    /** [ConfirmDialogColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    fun colors(
        containerColor: Color = Color.Unspecified,
        titleColor: Color = Color.Unspecified,
        textColor: Color = Color.Unspecified,
    ): ConfirmDialogColors = ConfirmDialogColors(containerColor, titleColor, textColor)
}

/**
 * Asks the person to confirm an action (M3 AlertDialog). It is open while it is in the composition: show it behind
 * `if (open)` and close it in [onConfirm] / [onDismiss]. [onDismiss] also runs on back and on a tap outside.
 * [destructive] paints the confirm action in the error color. Without [dismissText] there is only the confirm action.
 */
@Composable
fun ConfirmDialog(
    title: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
    text: String? = null,
    dismissText: String? = null,
    destructive: Boolean = false,
    colors: ConfirmDialogColors = ConfirmDialogDefaults.colors(),
    titleStyle: TextStyle? = null,
    shape: Shape? = null,
) {
    val scheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            PillButton(
                text = confirmText,
                onClick = onConfirm,
                style = ButtonStyle.Text,
                colors = if (destructive) PillButtonDefaults.colors(contentColor = scheme.error) else PillButtonDefaults.colors(),
            )
        },
        modifier = modifier,
        dismissButton = dismissText?.let { { PillButton(text = it, onClick = onDismiss, style = ButtonStyle.Text) } },
        icon = icon?.let { { Icon(it, contentDescription = null) } },
        title = { Text(title, style = titleStyle ?: MaterialTheme.typography.headlineSmall) },
        text = text?.let { { Text(it) } },
        shape = shape ?: AlertDialogDefaults.shape,
        containerColor = colors.containerColor.takeOrElse { AlertDialogDefaults.containerColor },
        iconContentColor = if (destructive) scheme.error else AlertDialogDefaults.iconContentColor,
        titleContentColor = colors.titleColor.takeOrElse { AlertDialogDefaults.titleContentColor },
        textContentColor = colors.textColor.takeOrElse { AlertDialogDefaults.textContentColor },
    )
}

/** A dialog has a window of its own and a preview only shows it on a screen, so this is an empty one. */
@Composable
private fun DialogScreen(dialog: @Composable () -> Unit) = Box(Modifier.fillMaxSize()) { dialog() }

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun ConfirmDialogPreview() {
    DialogScreen {
        ConfirmDialog(
            title = "Discard draft?",
            text = "Your changes to this trip will be lost.",
            confirmText = "Discard",
            dismissText = "Keep editing",
            onConfirm = {},
            onDismiss = {},
        )
    }
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun ConfirmDialogDestructivePreview() {
    DialogScreen {
        ConfirmDialog(
            icon = AppIcons.Delete,
            title = "Delete account?",
            text = "This removes your trips and payment methods for good.",
            confirmText = "Delete",
            dismissText = "Cancel",
            destructive = true,
            onConfirm = {},
            onDismiss = {},
        )
    }
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun ConfirmDialogSingleActionPreview() {
    DialogScreen { ConfirmDialog(title = "Booking confirmed", confirmText = "OK", onConfirm = {}, onDismiss = {}) }
}