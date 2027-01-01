package com.yandey.kmplate.core.datastore

import androidx.datastore.core.DataStore
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.transformLatest
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes

/**
 * A store whose value is over after a while (ADR 0044), for a draft that several screens edit. Once it is over nobody gets
 * it anymore: [data] and [current] give the default, [update] starts from it, and who observes [data] gets it at that moment.
 */
interface TemporaryKeyValueStore<T> : KeyValueStore<T> {
    /** Call it when the flow is completed or discarded: the value is gone at once. */
    suspend fun clear(): EmptyResult<DataError.Local>
}

/** The only way to a temporary file's value, so that no caller has to look at the time. */
internal class DataStoreTemporaryKeyValueStore<T>(
    dataStore: DataStore<TemporaryContent<T>>,
    defaultValue: T,
    private val limits: TemporaryLimits,
    private val clock: Clock,
    private val isCleaning: StateFlow<Boolean>,
) : TemporaryKeyValueStore<T> {
    private val nothing = TemporaryContent(defaultValue, times = null)
    private val file = DataStoreKeyValueStore(dataStore, nothing)

    @OptIn(ExperimentalCoroutinesApi::class)
    override val data: Flow<T> = file.data.transformLatest { stored ->
        if (!stored.isOver()) emit(stored.value)
        if (stored.times == null) return@transformLatest
        awaitEndOf(stored.times)
        write { if (it.isOver()) nothing else it }
        emit(nothing.value)
    }.distinctUntilChanged()

    override suspend fun current(): T = data.first()

    override suspend fun update(transform: (T) -> T): EmptyResult<DataError.Local> = write { stored ->
        val now = clock.now()
        val valid = if (stored.isOver()) nothing else stored
        when (val changed = transform(valid.value)) {
            nothing.value -> nothing
            valid.value -> valid
            else -> TemporaryContent(changed, limits.timesOf(firstSavedAt = valid.times?.firstSavedAt ?: now, changedAt = now))
        }
    }

    override suspend fun clear(): EmptyResult<DataError.Local> = write { nothing }

    /** Waits for the cleanup at the start of the app, which would delete a file that is written under its hands. */
    private suspend fun write(transform: (TemporaryContent<T>) -> TemporaryContent<T>): EmptyResult<DataError.Local> {
        isCleaning.first { !it }
        return file.update(transform)
    }

    private fun TemporaryContent<T>.isOver(): Boolean = times?.isOver(clock.now()) ?: false

    /** Looks again at least once a minute: a delay stands still while the phone sleeps. */
    private suspend fun awaitEndOf(times: SavedTimes) {
        while (!times.isOver(clock.now())) delay(minOf(times.expiresAt - clock.now(), 1.minutes))
    }
}