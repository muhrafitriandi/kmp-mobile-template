package com.yandey.kmplate.core.presentation.message

import app.cash.turbine.test
import com.yandey.kmplate.core.presentation.text.UiText
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class UserMessageControllerTest {
    private val controller = UserMessageController()
    private val offline = UserMessage(UiText.Dynamic("Offline"))
    private val saved = UserMessage(UiText.Dynamic("Saved"))

    @Test
    fun messages_areShownOneAtATime_inOrder() = runTest {
        controller.current.test {
            awaitItem() shouldBe null
            controller.post(offline)
            controller.post(saved)
            awaitItem() shouldBe offline

            controller.onResult(offline, MessageResult.Dismissed)
            awaitItem() shouldBe saved
            controller.onResult(saved, MessageResult.Dismissed)
            awaitItem() shouldBe null
        }
    }

    @Test
    fun anEqualMessage_isQueuedOnce_evenWhileItIsShown() = runTest {
        controller.current.test {
            awaitItem() shouldBe null
            controller.post(offline)
            awaitItem() shouldBe offline
            controller.post(offline)
            controller.post(UiText.Dynamic("Offline"))

            controller.onResult(offline, MessageResult.Dismissed)

            awaitItem() shouldBe null
        }
    }

    @Test
    fun aText_isPostedAsAPlainMessage() = runTest {
        controller.post(UiText.Dynamic("Saved"))

        controller.current.first() shouldBe UserMessage(UiText.Dynamic("Saved"), actionLabel = null, duration = MessageDuration.Short)
    }

    @Test
    fun messagesThatDifferOnlyInTheirAction_areNotDuplicates() = runTest {
        val withRetry = offline.copy(actionLabel = UiText.Dynamic("Retry"))
        controller.post(offline)
        controller.post(withRetry)

        controller.onResult(offline, MessageResult.Dismissed)

        controller.current.test { awaitItem() shouldBe withRetry }
    }

    @Test
    fun show_returnsTheResult_toEveryCallerOfAnEqualMessage() = runTest {
        val first = async { controller.show(offline) }
        val second = async { controller.show(offline) }
        testScheduler.runCurrent()

        controller.onResult(offline, MessageResult.ActionPerformed)

        first.await() shouldBe MessageResult.ActionPerformed
        second.await() shouldBe MessageResult.ActionPerformed
    }

    @Test
    fun aCancelledCaller_leavesItsMessageQueued() = runTest {
        val caller = async { controller.show(offline) }
        testScheduler.runCurrent()

        caller.cancel()

        controller.current.test { awaitItem() shouldBe offline }
    }

    @Test
    fun aResultForAMessageThatIsNotShown_isIgnored() = runTest {
        controller.post(offline)
        controller.post(saved)

        controller.onResult(saved, MessageResult.Dismissed)

        controller.current.test { awaitItem() shouldBe offline }
    }
}