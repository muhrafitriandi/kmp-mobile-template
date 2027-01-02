package com.yandey.kmplate.di

import com.yandey.kmplate.core.common.storage.AppDirectories
import com.yandey.kmplate.testEnvironment
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.koin.core.Koin
import org.koin.dsl.KoinAppDeclaration
import platform.Foundation.NSDate
import platform.Foundation.NSRunLoop
import platform.Foundation.dateWithTimeIntervalSinceNow
import platform.Foundation.runUntilDate

/**
 * The real graph on the simulator, started the way `iOSApp.init` starts it but without background work: the test bundle
 * lists no `BGTaskScheduler` identifiers. `BackgroundScheduler` and `BackgroundWork` resolve through the task queue here.
 */
class KoinGraphTest : KoinGraphContractTest() {
    override fun startGraph(config: KoinAppDeclaration): Koin = startKoinGraph(testEnvironment, config = config)

    /** The simulator shares its other folders with the system. */
    override fun ownFolders(directories: AppDirectories): List<String> = listOf(directories.files)

    override val staysOnTheDevice = listOf(
        // Emptied, and still open: the app keeps running.
        Regex("/[a-z_]+\\.json$"),
        Regex("/[a-z_]+\\.db(-wal|-shm|-journal)?$"),
        // Room's lock while it opens a database, always empty.
        Regex("/[a-z_]+\\.db\\.lck$"),
        // Says only that the app was opened before (EarlierInstall).
        Regex("/\\.opened$"),
        // Not the app's: without an installed app, a test shares this folder with the simulator's own programs.
        Regex("""/Documents/(com\.apple\.[^/]+/|AMDSQLite\.db)"""),
    )

    /** Tests run on the main thread here: its run loop has to turn while [test] waits for it. */
    override fun runWithMainThread(test: suspend () -> Unit) {
        val result = CoroutineScope(Dispatchers.Default).async { test() }
        while (result.isActive) NSRunLoop.mainRunLoop.runUntilDate(NSDate.dateWithTimeIntervalSinceNow(0.01))
        runBlocking { result.await() }
    }
}