package com.yandey.kmplate.feature.backgroundtasks.data.local

import com.yandey.kmplate.core.database.backgroundtasks.TaskEventDao
import com.yandey.kmplate.core.database.safeDbCall
import com.yandey.kmplate.feature.backgroundtasks.data.mapper.toEntity
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TaskEventKind
import org.koin.core.annotation.Factory
import kotlin.time.Clock
import kotlin.time.Instant

@Factory
internal class TaskEventLocalDataSourceImpl(
    private val dao: TaskEventDao,
    private val clock: Clock,
) : TaskEventLocalDataSource {
    override fun observeLatest(task: DemoTask) = dao.observeLatest(task.name, EVENTS_PER_TASK)

    override suspend fun record(task: DemoTask, kind: TaskEventKind) = safeDbCall { dao.insert(kind.toEntity(task, at = clock.now())) }

    override suspend fun prune(olderThan: Instant) = safeDbCall { dao.deleteOlderThan(olderThan.toEpochMilliseconds()) }

    override suspend fun clear() = safeDbCall { dao.deleteAll() }

    private companion object {
        /** Enough for a flaky task's three attempts with what led to them. */
        const val EVENTS_PER_TASK = 8
    }
}