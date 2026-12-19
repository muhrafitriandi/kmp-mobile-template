package com.yandey.kmplate.feature.backgroundtasks.data.local

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.database.backgroundtasks.TimerRunEntity
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TimerEnd
import kotlinx.coroutines.flow.Flow

/** The timer's latest attempt. Every write names its run, so a late write of a replaced attempt changes nothing. */
internal interface TimerRunLocalDataSource {
    fun observe(): Flow<TimerRunEntity?>

    /** Starts the attempt [runId] now, counting to [totalSeconds]. */
    suspend fun start(
        runId: String,
        attempt: Int,
        totalSeconds: Int,
    ): EmptyResult<DataError.Local>

    /** [elapsedSeconds] counted, now. */
    suspend fun beat(runId: String, elapsedSeconds: Int): EmptyResult<DataError.Local>

    suspend fun end(runId: String, end: TimerEnd): EmptyResult<DataError.Local>

    suspend fun clear(): EmptyResult<DataError.Local>
}