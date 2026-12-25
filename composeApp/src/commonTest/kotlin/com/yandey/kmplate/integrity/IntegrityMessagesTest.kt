package com.yandey.kmplate.integrity

import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.core.security.integrity.IntegrityFinding
import com.yandey.kmplate.core.security.integrity.IntegritySignal
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class IntegrityMessagesTest {
    @Test
    fun aSignalHasAFixButton_exactlyWhenASettingsPageUndoesIt() {
        IntegritySignal.entries.forEach { signal ->
            withClue(signal) { (IntegrityFinding(signal).fixLabel() != null) shouldBe (signal.fixedIn != null) }
        }
    }

    @Test
    fun theAppsThatWereFound_areNamed() {
        listOf(IntegritySignal.HARMFUL_APP, IntegritySignal.SCREEN_CONTROL_APP).forEach { signal ->
            val finding = IntegrityFinding(signal, details = listOf("Lucky Patcher", "Auto Clicker"))

            withClue(signal) { (finding.description() as UiText.Resource).args shouldBe listOf("Lucky Patcher, Auto Clicker") }
        }
    }
}