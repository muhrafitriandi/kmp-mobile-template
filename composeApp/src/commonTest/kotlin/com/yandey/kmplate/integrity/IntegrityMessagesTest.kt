package com.yandey.kmplate.integrity

import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.core.security.integrity.IntegrityFinding
import com.yandey.kmplate.core.security.integrity.IntegritySignal
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlin.test.Test

class IntegrityMessagesTest {
    @Test
    fun everySignal_hasASheet_andOnlyABlockingOneCanNotBeDismissed() {
        IntegritySignal.entries.forEach { signal ->
            withClue(signal) {
                val warning = IntegrityFinding(signal).toSheetMessage(blocking = false)
                val block = IntegrityFinding(signal).toSheetMessage(blocking = true)

                warning.dismissible shouldBe true
                block.dismissible shouldBe false
                // A second button only when the first one opens the settings.
                (warning.secondary != null) shouldBe (signal.fixedIn != null)
                (block.secondary ?: block.primary).text shouldNotBe (warning.secondary ?: warning.primary).text
            }
        }
    }

    @Test
    fun theAppsThatWereFound_areNamed() {
        listOf(IntegritySignal.HARMFUL_APP, IntegritySignal.SCREEN_CONTROL_APP).forEach { signal ->
            val sheet = IntegrityFinding(signal, details = listOf("Lucky Patcher", "Auto Clicker")).toSheetMessage(blocking = false)

            withClue(signal) { (sheet.description as UiText.Resource).args shouldBe listOf("Lucky Patcher, Auto Clicker") }
        }
    }
}