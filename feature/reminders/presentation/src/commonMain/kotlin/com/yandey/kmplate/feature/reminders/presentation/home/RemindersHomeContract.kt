package com.yandey.kmplate.feature.reminders.presentation.home

import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.platform.file.PickedFile
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds

internal data class RemindersHomeUiState(
    val text: String = "",
    val delay: ReminderDelay = ReminderDelay.SOON,
    val picture: LocalFile? = null,
)

/** When the reminder shows, from now. [SOON] leaves time to close the app and see it arrive. */
internal enum class ReminderDelay(val duration: Duration) {
    SOON(10.seconds),
    HOUR(1.hours),
    DAY(1.days),
}

/** The notification's own words, resolved on the screen: they show when the app may not be running. */
internal data class ReminderWords(
    val title: String,
    val topic: String,
    val done: String,
    val again: String,
)

internal sealed interface RemindersHomeUiEvent {
    data class TextChanged(val text: String) : RemindersHomeUiEvent

    data class DelayPicked(val delay: ReminderDelay) : RemindersHomeUiEvent

    data object PickPicture : RemindersHomeUiEvent

    data class PicturePicked(val picked: PickedFile) : RemindersHomeUiEvent

    data object RemovePicture : RemindersHomeUiEvent

    data object RemindMe : RemindersHomeUiEvent

    /** The user answered, now or some time ago, whether the app may show notifications. */
    data class NotificationsAnswered(
        val allowed: Boolean,
        val words: ReminderWords,
    ) : RemindersHomeUiEvent

    data object CancelReminder : RemindersHomeUiEvent

    data object Back : RemindersHomeUiEvent
}

internal sealed interface RemindersHomeUiEffect {
    data object AskForNotifications : RemindersHomeUiEffect

    data object OpenPicturePicker : RemindersHomeUiEffect

    data object GoBack : RemindersHomeUiEffect
}