package com.yandey.kmplate.feature.reminders.presentation.home

import androidx.lifecycle.SavedStateHandle
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.notification.AppNotification
import com.yandey.kmplate.core.notification.BundledSound
import com.yandey.kmplate.core.notification.NotificationAction
import com.yandey.kmplate.core.notification.NotificationError
import com.yandey.kmplate.core.notification.NotificationSound
import com.yandey.kmplate.core.notification.NotificationTopic
import com.yandey.kmplate.core.platform.file.PickedFile
import com.yandey.kmplate.core.platform.file.PickedFileError
import com.yandey.kmplate.core.presentation.message.MessageResult
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.core.testing.notification.FakeNotifications
import com.yandey.kmplate.core.testing.platform.FakeExternalActions
import com.yandey.kmplate.core.testing.platform.FakePickedFiles
import com.yandey.kmplate.core.testing.time.TestClock
import com.yandey.kmplate.core.testing.viewmodel.runViewModelTest
import com.yandey.kmplate.core.testing.viewmodel.test
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.Res
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.reminders_picture_too_large
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.reminders_picture_unreadable
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlin.test.Test
import kotlin.time.Duration.Companion.hours

class RemindersHomeViewModelTest {
    private val notifications = FakeNotifications()
    private val pickedFiles = FakePickedFiles()
    private val externalActions = FakeExternalActions()
    private val messages = UserMessageController()
    private val clock = TestClock()
    private val words = ReminderWords(title = "Your reminder", topic = "Reminders", done = "Done", again = "Remind me again")

    private fun viewModel(handle: SavedStateHandle = SavedStateHandle()) = RemindersHomeViewModel(handle, notifications, pickedFiles, externalActions, messages, clock)

    @Test
    fun aReminder_asksFirst_andIsScheduledAfterAYes() = runViewModelTest {
        val vm = viewModel()
        vm.onEvent(RemindersHomeUiEvent.TextChanged(" Call the garage "))
        vm.onEvent(RemindersHomeUiEvent.DelayPicked(ReminderDelay.HOUR))
        vm.test {
            states.expectMostRecentItem()
            vm.onEvent(RemindersHomeUiEvent.RemindMe)
            effects.awaitItem() shouldBe RemindersHomeUiEffect.AskForNotifications
        }
        notifications.scheduled.isEmpty() shouldBe true

        vm.onEvent(RemindersHomeUiEvent.NotificationsAnswered(allowed = true, words))

        val actions = listOf(NotificationAction.Run("Done", "reminders.done"), NotificationAction.Run("Remind me again", "reminders.again", argument = "HOUR"))
        val topic = NotificationTopic("reminders", "Reminders", NotificationSound.Custom(BundledSound.REMINDER_BELL))
        val reminder = AppNotification("reminder", "Your reminder", "Call the garage", topic, "kmplate://reminders", actions = actions)
        notifications.scheduled.values.single() shouldBe (reminder to clock.now() + 1.hours)
    }

    @Test
    fun aNo_schedulesNothing_andOffersTheSettings() = runViewModelTest {
        viewModel().onEvent(RemindersHomeUiEvent.NotificationsAnswered(allowed = false, words))

        notifications.scheduled.isEmpty() shouldBe true
        externalActions.calls shouldBe emptyList()
        messages.onResult(messages.current.filterNotNull().first(), MessageResult.ActionPerformed)

        externalActions.calls shouldBe listOf("openAppSettings")
    }

    @Test
    fun aTopicThatIsOff_alsoOffersTheSettings() = runViewModelTest {
        notifications.failure = NotificationError.NotAllowed
        viewModel().onEvent(RemindersHomeUiEvent.NotificationsAnswered(allowed = true, words))

        messages.onResult(messages.current.filterNotNull().first(), MessageResult.ActionPerformed)

        externalActions.calls shouldBe listOf("openAppSettings")
    }

    @Test
    fun cancelling_takesTheReminderBack() = runViewModelTest {
        val vm = viewModel()
        vm.onEvent(RemindersHomeUiEvent.NotificationsAnswered(allowed = true, words))

        vm.onEvent(RemindersHomeUiEvent.CancelReminder)

        notifications.scheduled.isEmpty() shouldBe true
    }

    @Test
    fun aPickedPicture_goesWithTheReminder_untilItIsRemoved() = runViewModelTest {
        val vm = viewModel()
        vm.test {
            states.expectMostRecentItem()
            vm.onEvent(RemindersHomeUiEvent.PickPicture)
            effects.awaitItem() shouldBe RemindersHomeUiEffect.OpenPicturePicker
        }
        vm.onEvent(RemindersHomeUiEvent.PicturePicked(PickedFile("content://photo/1")))
        vm.onEvent(RemindersHomeUiEvent.NotificationsAnswered(allowed = true, words))
        notifications.scheduled.values.single().first.image shouldBe FakePickedFiles.photo()

        vm.onEvent(RemindersHomeUiEvent.RemovePicture)
        vm.onEvent(RemindersHomeUiEvent.NotificationsAnswered(allowed = true, words))
        notifications.scheduled.values.single().first.image shouldBe null
    }

    @Test
    fun aPictureThatCantBeUsed_saysWhy_andLeavesTheOneBefore() = runViewModelTest {
        val vm = viewModel()
        vm.onEvent(RemindersHomeUiEvent.PicturePicked(PickedFile("content://photo/1")))
        listOf(
            Result.Success(FakePickedFiles.photo(sizeBytes = 11L * 1024 * 1024)) to UiText.Resource(Res.string.reminders_picture_too_large, 10),
            Result.Failure(PickedFileError.Unreadable) to UiText.Resource(Res.string.reminders_picture_unreadable),
        ).forEach { (next, message) ->
            pickedFiles.next = next
            vm.onEvent(RemindersHomeUiEvent.PicturePicked(PickedFile("content://photo/2")))

            val shown = messages.current.filterNotNull().first()
            shown.text shouldBe message
            messages.onResult(shown, MessageResult.Dismissed)
        }

        vm.state.value.picture shouldBe FakePickedFiles.photo()
    }

    @Test
    fun theTypedText_isRestoredFromTheHandle() = runViewModelTest {
        val handle = SavedStateHandle()
        viewModel(handle).onEvent(RemindersHomeUiEvent.TextChanged("Call the garage"))

        viewModel(handle).state.value.text shouldBe "Call the garage"
    }
}