package com.yandey.kmplate

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import com.yandey.kmplate.core.common.memory.LeakWatch
import com.yandey.kmplate.core.testing.memory.ReleaseWatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.core.context.stopKoin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.fail
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Turning the device replaces the activity while every singleton lives on. None of them may keep the old one, and with it all
 * its views (ADR 0036): the shell's gates, the message and sheet queues, screen protection, the bars that follow the theme.
 */
class ActivityLeakIntegrationTest {
    private val watcher = ReleaseWatcher()

    @BeforeTest
    fun startKoin() = startAppTestKoin(offlineDataModule())

    @AfterTest
    fun tearDown() {
        watcher.close()
        stopKoin()
    }

    @Test
    fun anActivityThatWasReplaced_isReleased() {
        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            repeat(TURNS) {
                scenario.onActivity { activity -> activity.setContent { EveryScreenApp(onNavigator = {}) } }
                scenario.moveToState(Lifecycle.State.RESUMED)
                scenario.onActivity(LeakWatch::expectReleased)
                scenario.recreate()
            }
            val isReleased = runBlocking { withTimeoutOrNull(LIMIT) { while (watcher.stillHeld().isNotEmpty()) delay(POLL) } != null }
            if (!isReleased) fail("A replaced activity is still held:\n${whatHoldsActivities()}")
        }
    }

    private companion object {
        const val TURNS = 2
        val LIMIT = 10.seconds
        val POLL = 100.milliseconds
    }
}