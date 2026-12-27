package com.yandey.kmplate.feature.reminders.presentation.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.yandey.kmplate.core.common.result.fold
import com.yandey.kmplate.core.notification.AppNotification
import com.yandey.kmplate.core.notification.NotificationError
import com.yandey.kmplate.core.notification.NotificationTopic
import com.yandey.kmplate.core.notification.Notifications
import com.yandey.kmplate.core.platform.ExternalActions
import com.yandey.kmplate.core.presentation.message.MessageResult
import com.yandey.kmplate.core.presentation.message.UserMessage
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.mvi.MviViewModel
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.Res
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.reminders_cancelled
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.reminders_not_allowed
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.reminders_refused
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.reminders_set
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.reminders_settings
import com.yandey.kmplate.feature.reminders.presentation.navigation.REMINDERS_LINK
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import kotlin.time.Clock

/** Asks for the permission only when the user wants a reminder. One reminder at a time: the next one takes its place. */
@KoinViewModel
internal class RemindersHomeViewModel(
    handle: SavedStateHandle,
    private val notifications: Notifications,
    private val externalActions: ExternalActions,
    private val messages: UserMessageController,
    private val clock: Clock,
) : MviViewModel<RemindersHomeUiState, RemindersHomeUiEvent, RemindersHomeUiEffect>(RemindersHomeUiState()) {
    init {
        saveInHandle(handle, KEY_TEXT, field = { it.text }, restore = { copy(text = it) })
    }

    override fun onEvent(event: RemindersHomeUiEvent) = when (event) {
        is RemindersHomeUiEvent.TextChanged -> updateState { copy(text = event.text) }
        is RemindersHomeUiEvent.DelayPicked -> updateState { copy(delay = event.delay) }
        RemindersHomeUiEvent.RemindMe -> sendEffect(RemindersHomeUiEffect.AskForNotifications)
        is RemindersHomeUiEvent.NotificationsAnswered -> if (event.allowed) remind(event.words) else sayTheyAreOff()
        RemindersHomeUiEvent.CancelReminder -> cancel()
        RemindersHomeUiEvent.Back -> sendEffect(RemindersHomeUiEffect.GoBack)
    }

    private fun remind(words: ReminderWords) {
        val reminder = AppNotification(REMINDER, words.title, state.value.text.trim(), NotificationTopic(TOPIC, words.topic), REMINDERS_LINK)
        launchSingle(Work.REMINDER) {
            notifications.schedule(reminder, at = clock.now() + state.value.delay.duration).fold(
                onSuccess = { messages.post(UiText.Resource(Res.string.reminders_set)) },
                onFailure = { error ->
                    when (error) {
                        NotificationError.NotAllowed -> sayTheyAreOff()
                        NotificationError.Refused -> messages.post(UiText.Resource(Res.string.reminders_refused))
                    }
                },
            )
        }
    }

    private fun cancel() {
        launchSingle(Work.REMINDER) {
            notifications.cancel(REMINDER).fold(
                onSuccess = { messages.post(UiText.Resource(Res.string.reminders_cancelled)) },
                onFailure = { messages.post(UiText.Resource(Res.string.reminders_refused)) },
            )
        }
    }

    /** Only the settings change a no. */
    private fun sayTheyAreOff() {
        viewModelScope.launch {
            val off = UserMessage(UiText.Resource(Res.string.reminders_not_allowed), actionLabel = UiText.Resource(Res.string.reminders_settings))
            // Opening the settings can only fail on a device without a settings app: nothing more to tell the user then.
            if (messages.show(off) == MessageResult.ActionPerformed) externalActions.openAppSettings()
        }
    }

    private enum class Work { REMINDER }

    private companion object {
        const val KEY_TEXT = "text"
        const val REMINDER = "reminder"

        /** Stable: with a new one, the user's choice for the old one is lost. */
        const val TOPIC = "reminders"
    }
}