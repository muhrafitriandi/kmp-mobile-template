package com.yandey.kmplate.core.presentation.sheet

import app.cash.turbine.test
import com.yandey.kmplate.core.presentation.text.UiText
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

/** Order, duplicates and cancelled callers are `ResultQueue`'s, covered by `UserMessageControllerTest`. */
class SheetControllerTest {
    private val controller = SheetController()
    private val update = SheetMessage(title = UiText.Dynamic("Update the app"), primary = SheetButton(UiText.Dynamic("Update")))
    private val terms = SheetMessage(title = UiText.Dynamic("New terms"), primary = SheetButton(UiText.Dynamic("Accept")))

    @Test
    fun sheets_areShownOneAtATime_andEachCallerGetsItsOwnResult() = runTest {
        val first = async { controller.show(update) }
        val second = async { controller.show(terms) }
        testScheduler.runCurrent()

        controller.current.test {
            awaitItem() shouldBe update
            controller.onResult(update, SheetResult.Secondary)
            awaitItem() shouldBe terms
            controller.onResult(terms, SheetResult.Dismissed)
            awaitItem() shouldBe null
        }

        first.await() shouldBe SheetResult.Secondary
        second.await() shouldBe SheetResult.Dismissed
    }

    @Test
    fun aSecondTapWhileTheSheetCloses_doesNotAnswerTheNextSheet() = runTest {
        controller.post(update)
        controller.post(terms)

        controller.onResult(update, SheetResult.Primary)
        controller.onResult(update, SheetResult.Primary)

        controller.current.test { awaitItem() shouldBe terms }
    }

    @Test
    fun theSameSheetAgainRightAfterItsAnswer_isANewOneForTheHost() = runTest {
        controller.post(update)
        val first = controller.head.first()

        // Between these two calls the host has no time to see that nothing is shown.
        controller.onResult(update, SheetResult.Primary)
        controller.post(update)

        val second = controller.head.first()
        second?.item shouldBe update
        (second === first) shouldBe false
    }
}