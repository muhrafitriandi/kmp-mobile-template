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

    /** One line per place in the app's code that waited: for what, and the calls that led to it. */
    val found: List<String>
        get() = violations.filterNot { it.asksForADirectory() }.mapNotNull { violation ->
            val callers = violation.stackTrace.filter { APP_PACKAGE in it.className && it.lineNumber > 0 }
            if (callers.isEmpty()) null else "${violation.javaClass.simpleName}: ${callers.joinToString(" < ") { "${it.fileName}:${it.lineNumber}" }}"
        }.distinct()

    /** Android itself checks, once, that `filesDir` or `cacheDir` exists: no file is opened, and there is no other way to its path. */
    private fun Throwable.asksForADirectory(): Boolean = stackTrace.any { it.className == "android.app.ContextImpl" && it.methodName in DIRECTORY_GETTERS }

    /** Before Android 9 `StrictMode` can't report to a listener, so [block] runs unchecked. */
    fun recordOnMainThread(block: () -> Unit) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return instrumentation.runOnMainSync(block)
        lateinit var before: StrictMode.ThreadPolicy
        instrumentation.runOnMainSync {
            before = StrictMode.getThreadPolicy()
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder()
                    .detectDiskReads()
                    .detectDiskWrites()
                    .detectNetwork()
                    .penaltyListener(Executor(Runnable::run)) { violations += it }
                    .build(),
            )
            block()
        }
        // StrictMode reports once the main thread is done with what it is running, and only while the listener is still set.
        instrumentation.waitForIdleSync()
        instrumentation.runOnMainSync { StrictMode.setThreadPolicy(before) }
    }

    private companion object {
        val DIRECTORY_GETTERS = setOf("getFilesDir", "getCacheDir")
        const val APP_PACKAGE = "com.yandey.kmplate"
    }
}