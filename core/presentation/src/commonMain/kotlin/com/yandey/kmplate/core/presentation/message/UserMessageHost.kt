package com.yandey.kmplate.core.presentation.message

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.yandey.kmplate.core.designsystem.component.MessageBar
import com.yandey.kmplate.core.presentation.text.asStringAsync
import kotlinx.coroutines.flow.collectLatest

/**
 * Shows [controller]'s messages one at a time as a design-system [MessageBar]. Placed once, at the app root above the
 * navigation host, so a message outlives the screen that sent it. Screens have no snackbar host of their own.
 */
@Composable
public fun UserMessageHost(controller: UserMessageController, modifier: Modifier = Modifier) {
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(controller) {
        controller.current.collectLatest { message ->
            if (message == null) return@collectLatest
            val result = snackbarHostState.showSnackbar(
                message = message.text.asStringAsync(),
                actionLabel = message.actionLabel?.asStringAsync(),
                // An indefinite message must be closable without its action.
                withDismissAction = message.duration == MessageDuration.Indefinite,
                duration = message.duration.toSnackbarDuration(),
            )
            controller.onResult(message, if (result == SnackbarResult.ActionPerformed) MessageResult.ActionPerformed else MessageResult.Dismissed)
        }
    }
    SnackbarHost(snackbarHostState, modifier) { data ->
        MessageBar(
            message = data.visuals.message,
            actionLabel = data.visuals.actionLabel,
            onActionClick = data::performAction,
            withDismissAction = data.visuals.withDismissAction,
            onDismiss = data::dismiss,
        )
    }
}

private fun MessageDuration.toSnackbarDuration(): SnackbarDuration = when (this) {
    MessageDuration.Short -> SnackbarDuration.Short
    MessageDuration.Long -> SnackbarDuration.Long
    MessageDuration.Indefinite -> SnackbarDuration.Indefinite
}