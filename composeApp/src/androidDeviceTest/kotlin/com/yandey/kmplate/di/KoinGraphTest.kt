package com.yandey.kmplate.di

import android.os.Build
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import com.yandey.kmplate.core.common.storage.AppDirectories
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

    override fun ownFolders(directories: AppDirectories): List<String> = listOf(File(directories.files).parent!!)

    override val staysOnTheDevice = listOf(
        // Emptied, and still open: the app keeps running.
        Regex("/files/(temporary/)?[a-z_]+\\.json$"),
        Regex("/databases/[a-z_]+\\.db(-wal|-shm|-journal)?$"),
        // Room's lock while it opens a database, always empty.
        Regex("/databases/[a-z_]+\\.db\\.lck$"),
        // Coil's list of its pictures, still open too: hashes of the ones it removed, no address and no picture.
        Regex("/cache/images/journal$"),
        // The key of the encrypted storage says nothing about the user, and an empty list of secrets.
        Regex("/shared_prefs/kmplate_(secure_store|data_keys)\\.xml$"),
        // WorkManager's list of tasks, with the app's own periodic ones.
        Regex("/no_backup/androidx\\.work\\.workdb"),
        // The system's web view: its settings and compiled code. Pages' data is removed.
        Regex("/(app_webview|cache/WebView)/|/shared_prefs/WebViewChromiumPrefs\\.xml$"),
        // The app's code, prepared for a faster start.
        Regex("/files/profile[Ii]nstalle[dr]|/code_cache/|/lib/"),
    )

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