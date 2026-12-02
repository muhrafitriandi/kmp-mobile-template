package com.yandey.kmplate.core.observability

import co.touchlab.kermit.Severity
import com.yandey.kmplate.core.observability.di.parseSeverity
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class ParseSeverityTest {
    @Test
    fun everyKermitName_isAccepted() {
        Severity.entries.forEach { parseSeverity(it.name) shouldBe it }
    }

    @Test
    fun anyOtherValue_failsWithTheKeyName() {
        listOf("debug", "DEBUG", "", "Trace").forEach { value ->
            val error = withClue("value=[$value]") { shouldThrow<IllegalStateException> { parseSeverity(value) } }
            ("MIN_LOG_SEVERITY" in error.message.orEmpty()) shouldBe true
        }
    }
}