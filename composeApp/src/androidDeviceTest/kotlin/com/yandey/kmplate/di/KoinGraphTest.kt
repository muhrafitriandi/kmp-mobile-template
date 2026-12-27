package com.yandey.kmplate.di

import android.os.Build
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import com.yandey.kmplate.testEnvironment
import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.string.shouldStartWith
import kotlinx.coroutines.runBlocking
import org.koin.android.ext.koin.androidContext
import org.koin.core.Koin
import org.koin.core.context.GlobalContext
import org.koin.dsl.KoinAppDeclaration
import java.io.File
import kotlin.test.Test

/**
 * The real graph on a device, started the way `KmplateApplication` starts it: on the main thread, with the app's `Context`
 * and background work.
 */
class KoinGraphTest : KoinGraphContractTest() {
    override fun startGraph(config: KoinAppDeclaration): Koin {
        slowCalls.recordOnMainThread {
            initKoin(testEnvironment) {
                androidContext(InstrumentationRegistry.getInstrumentation().targetContext)
                config()
            }
        }
        return GlobalContext.get()
    }

    /** Tests have a thread of their own here. */
    override fun runWithMainThread(test: suspend () -> Unit) = runBlocking { test() }

    @Test
    fun startingTheApp_neverWaitsForTheDiskOrTheNetwork_onTheMainThread() {
        withClue(slowCalls.found.joinToString("\n")) { slowCalls.found.shouldBeEmpty() }
    }

    /** Android reports slow calls to a listener since version 9, so before that nothing can be found. */
    @SdkSuppress(minSdkVersion = Build.VERSION_CODES.P)
    @Test
    fun aDiskReadOnTheMainThread_wouldBeFound() {
        val recorder = MainThreadSlowCalls()

        recorder.recordOnMainThread { File("/proc/self/cmdline").readBytes() }

        recorder.found.first() shouldStartWith "DiskReadViolation: KoinGraphTest.kt"
    }

    private companion object {
        /** Of every start in this process: most slow calls happen only in the first one, whichever test made it. */
        val slowCalls = MainThreadSlowCalls()
    }
}