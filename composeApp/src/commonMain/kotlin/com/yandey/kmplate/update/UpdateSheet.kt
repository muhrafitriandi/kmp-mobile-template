package com.yandey.kmplate.update

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.yandey.kmplate.composeapp.generated.resources.Res
import com.yandey.kmplate.composeapp.generated.resources.update_action
import com.yandey.kmplate.composeapp.generated.resources.update_text
import com.yandey.kmplate.composeapp.generated.resources.update_title
import com.yandey.kmplate.core.designsystem.component.MessageSheet
import com.yandey.kmplate.core.designsystem.component.SheetAction
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import org.jetbrains.compose.resources.stringResource

/** What the user sees instead of the app once the server refuses this version (ADR 0049). Nothing closes it: [onUpdate] opens the store. */
@Composable
internal fun UpdateSheet(onUpdate: () -> Unit) {
    MessageSheet(
        title = stringResource(Res.string.update_title),
        description = stringResource(Res.string.update_text),
        icon = AppIcons.Download,
        primaryAction = SheetAction(stringResource(Res.string.update_action)),
        onPrimaryClick = onUpdate,
        onDismissRequest = {},
        dismissible = false,
    )
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun UpdateSheetPreview() {
    UpdateSheet(onUpdate = {})
}