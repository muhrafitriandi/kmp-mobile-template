package com.yandey.kmplate.integrity

import com.yandey.kmplate.core.security.integrity.IntegritySignal
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class IntegrityPolicyImplTest {
    private val actions = IntegritySignal.entries.associateWith(IntegrityPolicyImpl()::actionFor)

    @Test
    fun everythingIsCounted_andNothingShutsTheUserOut() {
        actions.values shouldNotContain IntegrityAction.Ignore
        actions.values shouldNotContain IntegrityAction.Block
    }

    @Test
    fun theUserIsToldWhatTheyCanActOn() {
        actions.filterValues { it == IntegrityAction.Warn }.keys shouldBe
            setOf(
                IntegritySignal.DEVELOPER_OPTIONS,
                IntegritySignal.ROOTED,
                IntegritySignal.HOOKED,
                IntegritySignal.REPACKAGED,
                IntegritySignal.HARMFUL_APP,
                IntegritySignal.SCREEN_CONTROL_APP,
            )
    }

    @Test
    fun anAccessibilityService_isNeverAReasonToBotherTheUser() {
        actions[IntegritySignal.ACCESSIBILITY_SERVICE] shouldBe IntegrityAction.Report
    }
}