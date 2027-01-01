package com.yandey.kmplate.core.datastore

import androidx.datastore.core.DataStore
import com.yandey.kmplate.core.testing.time.TestClock
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** When a temporary value is over, to the millisecond. Its file is in `TemporaryKeyValueStoreIntegrationTest`. */
@OptIn(ExperimentalCoroutinesApi::class)
class TemporaryKeyValueStoreTest {
    private class InMemoryDataStore<T>(initial: T) : DataStore<T> {
        override val data = MutableStateFlow(initial)

        override suspend fun updateData(transform: suspend (t: T) -> T): T = transform(data.value).also { data.value = it }
    }

    private val file = InMemoryDataStore(TemporaryContent(TestSettings(), times = null))
    private val clock = TestClock()
    private val isCleaning = MutableStateFlow(false)

    private fun store(clock: Clock = this.clock) = DataStoreTemporaryKeyValueStore(file, TestSettings(), TemporaryLimits(expiresAfter = 1.days, atMost = 3.days), clock, isCleaning)

    /** A clock that moves with the test's virtual time, so that waiting for the end takes no time. */
    private fun TestScope.virtualClock() = object : Clock {
        override fun now(): Instant = TestClock.DEFAULT_INSTANT + currentTime.milliseconds
    }

    @Test
    fun aValue_isReadUntilTheLastMillisecond_andNeverAfter() = runTest {
        val store = store()
        store.update { it.copy(launchCount = 1) }

        clock.advanceBy(1.days - 1.milliseconds)
        store.current().launchCount shouldBe 1

        clock.advanceBy(1.milliseconds)
        store.current() shouldBe TestSettings()
        withClue("reading it removed it") { file.data.value.times shouldBe null }
    }

    @Test
    fun aChange_extendsTheTime_butNotBeyondTheFirstSave() = runTest {
        val store = store()
        store.update { it.copy(launchCount = 1) }

        repeat(5) {
            clock.advanceBy(12.hours)
            store.update { it.copy(launchCount = it.launchCount + 1) }
        }
        clock.advanceBy(12.hours - 1.milliseconds)
        store.current().launchCount shouldBe 6

        clock.advanceBy(1.milliseconds)
        store.current() shouldBe TestSettings()
    }

    @Test
    fun aReadOrAnUpdateThatChangesNothing_extendsNothing() = runTest {
        val store = store()
        store.update { it.copy(launchCount = 1) }

        clock.advanceBy(23.hours)
        store.current()
        store.update { it }
        clock.advanceBy(1.hours)

        store.current() shouldBe TestSettings()
    }

    @Test
    fun aChangeAfterTheEnd_startsFromTheDefault_withFullTimeAgain() = runTest {
        val store = store()
        store.update { it.copy(themeMode = "DARK", launchCount = 1) }
        clock.advanceBy(1.days)

        store.update { it.copy(launchCount = it.launchCount + 1) }

        clock.advanceBy(1.days - 1.milliseconds)
        store.current() shouldBe TestSettings(launchCount = 1)
    }

    @Test
    fun whoObservesTheValue_getsTheDefaultAtTheEnd() = runTest {
        val seen = mutableListOf<Pair<Int, Long>>()
        val store = store(virtualClock())
        store.update { it.copy(launchCount = 1) }
        backgroundScope.launch { store.data.collect { seen += it.launchCount to currentTime } }

        advanceTimeBy(12.hours)
        store.update { it.copy(launchCount = 2) }
        advanceTimeBy(2.days)

        seen shouldBe listOf(1 to 0L, 2 to 12.hours.inWholeMilliseconds, 0 to 36.hours.inWholeMilliseconds)
    }

    @Test
    fun aClockThatWasSetBack_endsTheValue_aCorrectionDoesNot() = runTest {
        val store = store()
        store.update { it.copy(launchCount = 1) }

        clock.advanceBy(-30.seconds)
        store.current().launchCount shouldBe 1

        clock.advanceBy(-10.minutes)
        store.current() shouldBe TestSettings()
    }

    @Test
    fun clearing_removesTheValueAtOnce_andSoDoesTheDefault() = runTest {
        val store = store()
        val ways: List<suspend () -> Unit> = listOf({ store.clear() }, { store.update { TestSettings() } })
        ways.forEach { remove ->
            store.update { it.copy(launchCount = 1) }

            remove()

            store.current() shouldBe TestSettings()
            file.data.value.times shouldBe null
        }
    }

    @Test
    fun aChangeDuringTheCleanup_waitsForIt() = runTest {
        isCleaning.value = true
        val store = store()

        backgroundScope.launch { store.update { it.copy(launchCount = 1) } }
        runCurrent()
        file.data.value.times shouldBe null

        isCleaning.value = false
        runCurrent()
        store.current().launchCount shouldBe 1
    }

    @Test
    fun aFailureToRemoveTheValue_stillGivesTheDefault() = runTest {
        val expired = TemporaryLimits(1.days, 3.days).timesOf(clock.now() - 2.days, clock.now() - 2.days)
        val fullDisk = object : DataStore<TemporaryContent<TestSettings>> {
            override val data: Flow<TemporaryContent<TestSettings>> = MutableStateFlow(TemporaryContent(TestSettings(launchCount = 1), expired))

            override suspend fun updateData(transform: suspend (t: TemporaryContent<TestSettings>) -> TemporaryContent<TestSettings>) =
                throw okio.IOException("No space left on device")
        }

        DataStoreTemporaryKeyValueStore(fullDisk, TestSettings(), TemporaryLimits(1.days, 3.days), clock, isCleaning).current() shouldBe TestSettings()
    }

    @Test
    fun limitsThatMakeNoSense_areRefused() {
        listOf(0.days to 1.days, (-1).days to 1.days, 2.days to 1.days).forEach { (expiresAfter, atMost) ->
            withClue("$expiresAfter, $atMost") { shouldThrow<IllegalArgumentException> { TemporaryLimits(expiresAfter, atMost) } }
        }
    }
}