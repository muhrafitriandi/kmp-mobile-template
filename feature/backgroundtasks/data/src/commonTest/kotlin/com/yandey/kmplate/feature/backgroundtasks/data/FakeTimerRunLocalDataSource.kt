package com.yandey.kmplate.feature.backgroundtasks.data

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.database.backgroundtasks.TimerRunEntity
import com.yandey.kmplate.feature.backgroundtasks.data.local.TimerRunLocalDataSource
import com.yandey.kmplate.feature.backgroundtasks.data.mapper.toColumn
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TimerEnd
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * The timer row in memory, with the DAO's rule: a write for another run changes nothing. Times come from [nowMillis]
 * (pass the test scheduler's `currentTime` to see virtual time). [failure] fails every write.
 */
internal class FakeTimerRunLocalDataSource(private val nowMillis: () -> Long = { 0 }) : TimerRunLocalDataSource {
    val row = MutableStateFlow<TimerRunEntity?>(null)
    var failure: DataError.Local? = null

    override fun observe() = row

    override suspend fun start(
        runId: String,
        attempt: Int,
        totalSeconds: Int,
    ) = write {
        row.value = TimerRunEntity(
            runId = runId,
            attempt = attempt,
            totalSeconds = totalSeconds,
            elapsedSeconds = 0,
            startedAtMillis = nowMillis(),
            lastBeatAtMillis = nowMillis(),
            ended = null,
        )
    }

    override suspend fun beat(runId: String, elapsedSeconds: Int) = update(runId) { copy(elapsedSeconds = elapsedSeconds, lastBeatAtMillis = nowMillis()) }

    override suspend fun end(runId: String, end: TimerEnd) = update(runId) { copy(ended = end.toColumn()) }

    override suspend fun clear() = write { row.value = null }

    private fun update(runId: String, change: TimerRunEntity.() -> TimerRunEntity) = write {
        row.value = row.value?.let { if (it.runId == runId) it.change() else it }
    }

    private fun write(block: () -> Unit): EmptyResult<DataError.Local> = failure?.let { Result.Failure(it) } ?: Result.Success(block())
}