package com.yandey.kmplate.feature.reminders.presentation.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.yandey.kmplate.core.common.result.fold
import com.yandey.kmplate.core.notification.AppNotification
import com.yandey.kmplate.core.notification.BundledSound
import com.yandey.kmplate.core.notification.NotificationAction
import com.yandey.kmplate.core.notification.NotificationError
import com.yandey.kmplate.core.notification.NotificationSound
import com.yandey.kmplate.core.notification.NotificationTopic
import com.yandey.kmplate.core.notification.Notifications
import com.yandey.kmplate.core.platform.ExternalActions
import com.yandey.kmplate.core.platform.file.PickedFile
import com.yandey.kmplate.core.platform.file.PickedFileError
import com.yandey.kmplate.core.platform.file.PickedFiles
import com.yandey.kmplate.core.presentation.message.MessageResult
import com.yandey.kmplate.core.presentation.message.UserMessage
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.mvi.MviViewModel
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.Res
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.reminders_cancelled
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.reminders_not_allowed
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.reminders_picture_too_large
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.reminders_picture_unreadable
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.reminders_refused
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.reminders_set
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.reminders_settings
import com.yandey.kmplate.feature.reminders.presentation.navigation.REMINDERS_LINK
import com.yandey.kmplate.feature.reminders.presentation.notification.ReminderAgain
import com.yandey.kmplate.feature.reminders.presentation.notification.ReminderDone
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import kotlin.time.Clock

/** Asks for the permission only when the user wants a reminder. One reminder at a time: the next one takes its place. */
@KoinViewModel
internal class RemindersHomeViewModel(
    handle: SavedStateHandle,
    private val notifications: Notifications,
    private val pickedFiles: PickedFiles,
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
        RemindersHomeUiEvent.PickPicture -> sendEffect(RemindersHomeUiEffect.OpenPicturePicker)
        is RemindersHomeUiEvent.PicturePicked -> keepPicture(event.picked)
        RemindersHomeUiEvent.RemovePicture -> updateState { copy(picture = null) }
        RemindersHomeUiEvent.RemindMe -> sendEffect(RemindersHomeUiEffect.AskForNotifications)
        is RemindersHomeUiEvent.NotificationsAnswered -> if (event.allowed) remind(event.words) else sayTheyAreOff()
        RemindersHomeUiEvent.CancelReminder -> cancel()
        RemindersHomeUiEvent.Back -> sendEffect(RemindersHomeUiEffect.GoBack)
    }

    /** A picture that can't be used leaves the one before it as it was. */
    private fun keepPicture(picked: PickedFile) {
        launchLatest(Work.PICTURE) {
            pickedFiles.keep(picked, maxSizeBytes = PICTURE_MAX_MEGABYTES * BYTES_PER_MEGABYTE).fold(
                onSuccess = { updateState { copy(picture = it) } },
                onFailure = { error ->
                    when (error) {
                        is PickedFileError.TooLarge -> messages.post(UiText.Resource(Res.string.reminders_picture_too_large, PICTURE_MAX_MEGABYTES))
                        PickedFileError.Unreadable -> messages.post(UiText.Resource(Res.string.reminders_picture_unreadable))
                    }
                },
            )
        }
    }

    private fun remind(words: ReminderWords) {
        val reminder = AppNotification(
            id = REMINDER,
            title = words.title,
            text = state.value.text.trim(),
            topic = NotificationTopic(TOPIC, words.topic, NotificationSound.Custom(BundledSound.REMINDER_BELL)),
            link = REMINDERS_LINK,
            image = state.value.picture,
            actions = listOf(
                NotificationAction.Run(words.done, ReminderDone.ID),
                NotificationAction.Run(words.again, ReminderAgain.ID, argument = state.value.delay.name),
            ),
        )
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

    private enum class Work { REMINDER, PICTURE }

    private companion object {
        const val KEY_TEXT = "text"
        const val REMINDER = "reminder"

        /** Stable: with a new one, the user's choice for the old one is lost. */
        const val TOPIC = "reminders"

        /** What iOS shows in a notification at most. */
        const val PICTURE_MAX_MEGABYTES = 10
        const val BYTES_PER_MEGABYTE = 1024L * 1024
    }
}