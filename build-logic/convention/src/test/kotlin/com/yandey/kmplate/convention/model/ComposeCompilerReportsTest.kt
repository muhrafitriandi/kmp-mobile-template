package com.yandey.kmplate.convention.model

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ComposeCompilerReportsTest {
    @Test
    fun onlyTrueTurnsTheReportsOn() {
        assertTrue(ComposeCompilerReports.isEnabled("true"))
        assertTrue(ComposeCompilerReports.isEnabled("TRUE"))
        listOf(null, "", "false", "yes", "1", "ture").forEach { assertFalse(ComposeCompilerReports.isEnabled(it), "'$it'") }
    }
}