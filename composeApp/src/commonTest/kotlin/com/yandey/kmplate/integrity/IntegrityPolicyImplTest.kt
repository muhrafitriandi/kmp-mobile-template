package com.yandey.kmplate.integrity

import com.yandey.kmplate.core.security.integrity.IntegritySignal
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class IntegrityPolicyImplTest {
    private val actions = IntegritySignal.entries.associateWith(IntegrityPolicyImpl()::actionFor)

    @Test
    fun everythingIsCounted() {
        actions.values shouldNotContain IntegrityAction.Ignore
    }

    @Test
    fun aRiskyDevice_isShutOut() {
        actions.filterValues { it == IntegrityAction.Block }.keys shouldBe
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
    fun anAccessibilityService_isNeverAReasonToShutTheUserOut() {
        actions[IntegritySignal.ACCESSIBILITY_SERVICE] shouldBe IntegrityAction.Report
    }
}