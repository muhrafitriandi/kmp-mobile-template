package com.yandey.kmplate.integrity

import com.yandey.kmplate.composeapp.generated.resources.Res
import com.yandey.kmplate.composeapp.generated.resources.integrity_action_apps
import com.yandey.kmplate.composeapp.generated.resources.integrity_action_check_again
import com.yandey.kmplate.composeapp.generated.resources.integrity_action_continue
import com.yandey.kmplate.composeapp.generated.resources.integrity_action_developer_settings
import com.yandey.kmplate.composeapp.generated.resources.integrity_app_text
import com.yandey.kmplate.composeapp.generated.resources.integrity_app_title
import com.yandey.kmplate.composeapp.generated.resources.integrity_control_text
import com.yandey.kmplate.composeapp.generated.resources.integrity_control_title
import com.yandey.kmplate.composeapp.generated.resources.integrity_copy_text
import com.yandey.kmplate.composeapp.generated.resources.integrity_copy_title
import com.yandey.kmplate.composeapp.generated.resources.integrity_developer_text
import com.yandey.kmplate.composeapp.generated.resources.integrity_developer_title
import com.yandey.kmplate.composeapp.generated.resources.integrity_device_text
import com.yandey.kmplate.composeapp.generated.resources.integrity_device_title
import com.yandey.kmplate.core.designsystem.component.ButtonStyle
import com.yandey.kmplate.core.platform.SystemSettingsPage
import com.yandey.kmplate.core.presentation.sheet.SheetButton
import com.yandey.kmplate.core.presentation.sheet.SheetIcon
import com.yandey.kmplate.core.presentation.sheet.SheetImage
import com.yandey.kmplate.core.presentation.sheet.SheetMessage
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.core.security.integrity.IntegrityFinding
import com.yandey.kmplate.core.security.integrity.IntegritySignal

/** The settings page where the user can undo what was found, or null when there is none. */
internal val IntegritySignal.fixedIn: SystemSettingsPage?
    get() = when (this) {
        IntegritySignal.DEVELOPER_OPTIONS, IntegritySignal.USB_DEBUGGING -> SystemSettingsPage.DeveloperOptions

        IntegritySignal.HARMFUL_APP, IntegritySignal.SCREEN_CONTROL_APP -> SystemSettingsPage.InstalledApps

        IntegritySignal.DEBUGGER,
        IntegritySignal.EMULATOR,
        IntegritySignal.ROOTED,
        IntegritySignal.HOOKED,
        IntegritySignal.REPACKAGED,
        IntegritySignal.ACCESSIBILITY_SERVICE,
        -> null
    }

/** The sheet for this finding: the way to fix it first, if there is one. A [blocking] one has no way around it. */
internal fun IntegrityFinding.toSheetMessage(blocking: Boolean): SheetMessage {
    val fix = when (signal.fixedIn) {
        SystemSettingsPage.DeveloperOptions -> SheetButton(UiText.Resource(Res.string.integrity_action_developer_settings))
        SystemSettingsPage.InstalledApps -> SheetButton(UiText.Resource(Res.string.integrity_action_apps))
        null -> null
    }
    val goOn = UiText.Resource(if (blocking) Res.string.integrity_action_check_again else Res.string.integrity_action_continue)
    return SheetMessage(
        title = title(),
        description = description(),
        image = SheetImage.Icon(SheetIcon.Warning),
        primary = fix ?: SheetButton(goOn),
        secondary = fix?.let { SheetButton(goOn, style = ButtonStyle.Text) },
        dismissible = !blocking,
    )
}

private fun IntegrityFinding.title(): UiText = UiText.Resource(
    when (signal) {
        IntegritySignal.DEVELOPER_OPTIONS, IntegritySignal.USB_DEBUGGING -> Res.string.integrity_developer_title
        IntegritySignal.HARMFUL_APP -> Res.string.integrity_app_title
        IntegritySignal.SCREEN_CONTROL_APP -> Res.string.integrity_control_title
        IntegritySignal.REPACKAGED -> Res.string.integrity_copy_title
        else -> Res.string.integrity_device_title
    },
)

private fun IntegrityFinding.description(): UiText = when (signal) {
    IntegritySignal.DEVELOPER_OPTIONS, IntegritySignal.USB_DEBUGGING -> UiText.Resource(Res.string.integrity_developer_text)
    IntegritySignal.HARMFUL_APP -> UiText.Resource(Res.string.integrity_app_text, details.joinToString())
    IntegritySignal.SCREEN_CONTROL_APP -> UiText.Resource(Res.string.integrity_control_text, details.joinToString())
    IntegritySignal.REPACKAGED -> UiText.Resource(Res.string.integrity_copy_text)
    else -> UiText.Resource(Res.string.integrity_device_text)
}