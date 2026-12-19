package com.yandey.kmplate.feature.backgroundtasks.data.local

import com.yandey.kmplate.core.common.result.asEmptyResult
import com.yandey.kmplate.core.database.backgroundtasks.TimerRunDao
import com.yandey.kmplate.core.database.backgroundtasks.TimerRunEntity
import com.yandey.kmplate.core.database.safeDbCall
import com.yandey.kmplate.feature.backgroundtasks.data.mapper.toColumn
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TimerEnd
import org.koin.core.annotation.Factory
import kotlin.time.Clock

@Factory
internal class TimerRunLocalDataSourceImpl(
    private val dao: TimerRunDao,
    private val clock: Clock,
) : TimerRunLocalDataSource {
    override fun observe() = dao.observe()

    override suspend fun start(
        runId: String,
        attempt: Int,
        totalSeconds: Int,
    ) = safeDbCall {
        val now = clock.now().toEpochMilliseconds()
        dao.start(
            TimerRunEntity(
                runId = runId,
                attempt = attempt,
                totalSeconds = totalSeconds,
                elapsedSeconds = 0,
                startedAtMillis = now,
                lastBeatAtMillis = now,
                ended = null,
            ),
        )
    }

    override suspend fun beat(runId: String, elapsedSeconds: Int) = safeDbCall { dao.beat(runId, elapsedSeconds, clock.now().toEpochMilliseconds()) }.asEmptyResult()

    override suspend fun end(runId: String, end: TimerEnd) = safeDbCall { dao.end(runId, end.toColumn()) }.asEmptyResult()

    override suspend fun clear() = safeDbCall { dao.deleteAll() }
}