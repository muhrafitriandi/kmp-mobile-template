package com.yandey.kmplate.feature.backgroundtasks.data.local

import com.yandey.kmplate.core.common.result.asEmptyResult
import com.yandey.kmplate.core.database.backgroundtasks.TaskRunLogDao
import com.yandey.kmplate.core.database.backgroundtasks.TaskRunLogEntity
import com.yandey.kmplate.core.database.safeDbCall
import com.yandey.kmplate.feature.backgroundtasks.data.mapper.toColumn
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.RunOutcome
import org.koin.core.annotation.Factory
import kotlin.time.Clock
import kotlin.time.Instant

@Factory
internal class TaskRunLocalDataSourceImpl(
    private val dao: TaskRunLogDao,
    private val clock: Clock,
) : TaskRunLocalDataSource {
    override fun observeLatest() = dao.observeLatest(LOG_SIZE)

    override suspend fun record(
        task: DemoTask,
        attempt: Int,
        outcome: RunOutcome,
    ) = safeDbCall {
        dao.insert(TaskRunLogEntity(task = task.name, attempt = attempt, outcome = outcome.toColumn(), finishedAtMillis = clock.now().toEpochMilliseconds()))
    }

    override suspend fun prune(olderThan: Instant) = safeDbCall { dao.deleteOlderThan(olderThan.toEpochMilliseconds()) }.asEmptyResult()

    override suspend fun clear() = safeDbCall { dao.deleteAll() }

    private companion object {
        const val LOG_SIZE = 50
    }
}