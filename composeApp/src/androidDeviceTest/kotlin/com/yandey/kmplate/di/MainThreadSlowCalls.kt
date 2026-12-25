package com.yandey.kmplate.di

import android.os.Build
import android.os.StrictMode
import android.os.strictmode.Violation
import androidx.test.platform.app.InstrumentationRegistry
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executor

/** Runs code on the main thread and keeps every disk or network access it makes there, found by Android's `StrictMode`. */
internal class MainThreadSlowCalls {
    private val violations = CopyOnWriteArrayList<Violation>()

    /** One line per access: what it was, and the app's code that led to it. */
    val found: List<String>
        get() = violations.map { violation ->
            val callers = violation.stackTrace.filter { APP_PACKAGE in it.className && it.fileName != null }
            "${violation.javaClass.simpleName}: ${callers.joinToString(" < ") { "${it.fileName}:${it.lineNumber}" }}"
        }

    /** Before Android 9 `StrictMode` can't report to a listener, so [block] runs unchecked. */
    fun recordOnMainThread(block: () -> Unit) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.runOnMainSync {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return@runOnMainSync block()
            val before = StrictMode.getThreadPolicy()
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder()
                    .detectDiskReads()
                    .detectDiskWrites()
                    .detectNetwork()
                    .penaltyListener(Executor(Runnable::run)) { violations += it }
                    .build(),
            )
            try {
                block()
            } finally {
                StrictMode.setThreadPolicy(before)
            }
        }
        // StrictMode reports once the main thread is done with what it is running.
        instrumentation.waitForIdleSync()
    }

    private companion object {
        const val APP_PACKAGE = "com.yandey.kmplate"
    }
}