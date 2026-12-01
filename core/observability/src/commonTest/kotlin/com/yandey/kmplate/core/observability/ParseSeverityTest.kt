package com.yandey.kmplate.core.observability

import co.touchlab.kermit.Severity
import com.yandey.kmplate.core.observability.di.parseSeverity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ParseSeverityTest {
    @Test
    fun everyKermitName_isAccepted() {
        Severity.entries.forEach { assertEquals(it, parseSeverity(it.name)) }
    }

    @Test
    fun anyOtherValue_failsWithTheKeyName() {
        listOf("debug", "DEBUG", "", "Trace").forEach { value ->
            val error = assertFailsWith<IllegalStateException>("value=[$value]") { parseSeverity(value) }
            assertEquals(true, "MIN_LOG_SEVERITY" in error.message.orEmpty())
        }
    }
}