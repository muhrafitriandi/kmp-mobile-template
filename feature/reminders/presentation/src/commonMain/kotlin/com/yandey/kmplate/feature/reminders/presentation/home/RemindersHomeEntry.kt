package com.yandey.kmplate.feature.reminders.presentation.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.notification.rememberNotificationPermission
import com.yandey.kmplate.core.platform.file.PickableFiles
import com.yandey.kmplate.core.platform.file.rememberFilePicker
import com.yandey.kmplate.core.presentation.mvi.ObserveEffects
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.Res
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.reminders_notification_again
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.reminders_notification_done
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.reminders_notification_title
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.reminders_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun RemindersHomeEntry(navigator: Navigator) {
    val viewModel = koinViewModel<RemindersHomeViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val words = ReminderWords(
        title = stringResource(Res.string.reminders_notification_title),
        topic = stringResource(Res.string.reminders_title),
        done = stringResource(Res.string.reminders_notification_done),
        again = stringResource(Res.string.reminders_notification_again),
    )
    val permission = rememberNotificationPermission { allowed -> viewModel.onEvent(RemindersHomeUiEvent.NotificationsAnswered(allowed, words)) }
    val filePicker = rememberFilePicker { viewModel.onEvent(RemindersHomeUiEvent.PicturePicked(it)) }

    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            RemindersHomeUiEffect.AskForNotifications -> permission.request()
            RemindersHomeUiEffect.OpenPicturePicker -> filePicker.pick(PickableFiles.Photo)
            RemindersHomeUiEffect.GoBack -> navigator.goBack()
        }
    }

    RemindersHomeScreen(state = state, onEvent = viewModel::onEvent)
}