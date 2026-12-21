package com.yandey.kmplate.core.presentation.form

import androidx.compose.runtime.Composable
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.yandey.kmplate.core.designsystem.component.ConfirmDialog
import com.yandey.kmplate.core.presentation.generated.resources.Res
import com.yandey.kmplate.core.presentation.generated.resources.common_unsaved_changes_discard
import com.yandey.kmplate.core.presentation.generated.resources.common_unsaved_changes_keep_editing
import com.yandey.kmplate.core.presentation.generated.resources.common_unsaved_changes_text
import com.yandey.kmplate.core.presentation.generated.resources.common_unsaved_changes_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Asks before Back throws an edited form away (kmp-form-validation, "Unsaved changes"). While [edited], system back and the
 * iOS swipe go to [onBack], the same event the top bar's back button sends; the ViewModel then sets [asking] instead of
 * navigating. [onDiscard] leaves, [onKeepEditing] (the dialog dismissed) stays. A screen that isn't edited goes back as usual.
 */
@Composable
fun UnsavedChangesGuard(
    edited: Boolean,
    asking: Boolean,
    onBack: () -> Unit,
    onDiscard: () -> Unit,
    onKeepEditing: () -> Unit,
) {
    NavigationBackHandler(state = rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = edited, onBackCompleted = onBack)
    if (asking) {
        ConfirmDialog(
            title = stringResource(Res.string.common_unsaved_changes_title),
            text = stringResource(Res.string.common_unsaved_changes_text),
            confirmText = stringResource(UnsavedChangesGuardDefaults.discardText),
            dismissText = stringResource(UnsavedChangesGuardDefaults.keepEditingText),
            destructive = true,
            onConfirm = onDiscard,
            onDismiss = onKeepEditing,
        )
    }
}

/** The dialog's buttons, in the app's language. Tests find them with `getString(UnsavedChangesGuardDefaults.discardText)`. */
object UnsavedChangesGuardDefaults {
    /** Leaves and throws the edits away. */
    val discardText: StringResource = Res.string.common_unsaved_changes_discard

    /** Closes the dialog and stays on the form. */
    val keepEditingText: StringResource = Res.string.common_unsaved_changes_keep_editing
}