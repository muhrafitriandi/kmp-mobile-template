package com.yandey.kmplate.feature.reminders.presentation.home

import androidx.lifecycle.SavedStateHandle
import com.yandey.kmplate.core.notification.AppNotification
import com.yandey.kmplate.core.notification.NotificationError
import com.yandey.kmplate.core.notification.NotificationTopic
import com.yandey.kmplate.core.presentation.message.MessageResult
import com.yandey.kmplate.core.presentation.message.UserMessageController
import com.yandey.kmplate.core.testing.notification.FakeNotifications
import com.yandey.kmplate.core.testing.platform.FakeExternalActions
import com.yandey.kmplate.core.testing.time.TestClock
import com.yandey.kmplate.core.testing.viewmodel.runViewModelTest
import com.yandey.kmplate.core.testing.viewmodel.test
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlin.test.Test
import kotlin.time.Duration.Companion.hours

class RemindersHomeViewModelTest {
    private val notifications = FakeNotifications()
    private val externalActions = FakeExternalActions()
    private val messages = UserMessageController()
    private val clock = TestClock()
    private val words = ReminderWords(title = "Your reminder", topic = "Reminders")

    private fun viewModel(handle: SavedStateHandle = SavedStateHandle()) = RemindersHomeViewModel(handle, notifications, externalActions, messages, clock)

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

        notifications.scheduled.values.single() shouldBe
            (AppNotification("reminder", "Your reminder", "Call the garage", NotificationTopic("reminders", "Reminders"), "kmplate://reminders") to clock.now() + 1.hours)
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
    fun theTypedText_survivesTheEndOfTheProcess() = runViewModelTest {
        val handle = SavedStateHandle()
        viewModel(handle).onEvent(RemindersHomeUiEvent.TextChanged("Call the garage"))

        viewModel(handle).state.value.text shouldBe "Call the garage"
    }
}