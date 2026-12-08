package com.yandey.kmplate.core.observability

import io.kotest.matchers.shouldBe
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.getUnhandledExceptionHook
import kotlin.native.setUnhandledExceptionHook
import kotlin.test.Test

/** The iOS side of the hook contract the Android host test checks: report first, then the hook that was there before. */
@OptIn(ExperimentalNativeApi::class)
class UncaughtExceptionHookTest {
    @Test
    fun reportsTheException_thenStillRunsThePreviousHook() {
        val calls = mutableListOf<String>()
        val original = setUnhandledExceptionHook { calls += "previous: ${it.message}" }
        try {
            installUncaughtExceptionHook { calls += "report: ${it.message}" }

            // The runtime calls the hook and then terminates; calling it directly checks the chain without the crash.
            getUnhandledExceptionHook()?.invoke(IllegalStateException("boom"))

            calls shouldBe listOf("report: boom", "previous: boom")
        } finally {
            setUnhandledExceptionHook(original)
        }
    }
}