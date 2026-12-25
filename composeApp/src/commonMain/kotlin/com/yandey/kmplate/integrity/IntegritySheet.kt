package com.yandey.kmplate.integrity

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.yandey.kmplate.composeapp.generated.resources.Res
import com.yandey.kmplate.composeapp.generated.resources.integrity_action_check_again
import com.yandey.kmplate.core.designsystem.component.ButtonStyle
import com.yandey.kmplate.core.designsystem.component.MessageSheet
import com.yandey.kmplate.core.designsystem.component.SheetAction
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.presentation.text.asString
import com.yandey.kmplate.core.security.integrity.IntegrityFinding
import com.yandey.kmplate.core.security.integrity.IntegritySignal
import org.jetbrains.compose.resources.stringResource

/**
 * What the user sees instead of the app while [finding] is there (ADR 0031). Nothing closes it: no swipe, tap outside, back or
 * button. [onFix] opens the settings page that undoes it and [onCheckAgain] looks once more; only a check that finds nothing
 * takes the sheet away. It isn't a `SheetMessage`: those wait in a queue and end with a tap.
 */
@Composable
internal fun IntegritySheet(
    finding: IntegrityFinding,
    onFix: () -> Unit,
    onCheckAgain: () -> Unit,
) {
    val fix = finding.fixLabel()?.asString()
    val checkAgain = stringResource(Res.string.integrity_action_check_again)
    MessageSheet(
        title = finding.title().asString(),
        description = finding.description().asString(),
        icon = AppIcons.Warning,
        primaryAction = SheetAction(fix ?: checkAgain),
        onPrimaryClick = if (fix != null) onFix else onCheckAgain,
        secondaryAction = fix?.let { SheetAction(checkAgain, style = ButtonStyle.Text) },
        onSecondaryClick = onCheckAgain,
        onDismissRequest = {},
        dismissible = false,
    )
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun IntegritySheetPreview() {
    IntegritySheet(IntegrityFinding(IntegritySignal.SCREEN_CONTROL_APP, details = listOf("Auto Clicker")), onFix = {}, onCheckAgain = {})
}