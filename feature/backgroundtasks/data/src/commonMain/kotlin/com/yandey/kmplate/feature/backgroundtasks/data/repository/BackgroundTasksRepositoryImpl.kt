package com.yandey.kmplate.feature.backgroundtasks.data.repository

import com.yandey.kmplate.core.background.BackgroundScheduler
import com.yandey.kmplate.core.background.NoPayload
import com.yandey.kmplate.core.background.OneTimeTask
import com.yandey.kmplate.core.background.ScheduleError
import com.yandey.kmplate.core.background.TaskConstraints
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.flatMap
import com.yandey.kmplate.core.common.result.mapError
import com.yandey.kmplate.feature.backgroundtasks.data.background.DemoTasks
import com.yandey.kmplate.feature.backgroundtasks.data.local.TaskEventLocalDataSource
import com.yandey.kmplate.feature.backgroundtasks.data.local.TimerRunLocalDataSource
import com.yandey.kmplate.feature.backgroundtasks.data.mapper.toBackgroundTasksError
import com.yandey.kmplate.feature.backgroundtasks.data.mapper.toDemoStatus
import com.yandey.kmplate.feature.backgroundtasks.data.mapper.toDomain
import com.yandey.kmplate.feature.backgroundtasks.domain.model.BackgroundTasksError
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTaskStatus
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TaskEvent
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TaskEventKind
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TimerRun
import com.yandey.kmplate.feature.backgroundtasks.domain.model.UniquePolicy
import com.yandey.kmplate.feature.backgroundtasks.domain.repository.BackgroundTasksRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single

/**
 * Each sample task is one unique name, so its status can be observed. Its events are what this repository was asked and
 * the platform answered (scheduled, kept, replaced, refused, cancel requested), then what the handlers did.
 */
@Single
internal class BackgroundTasksRepositoryImpl(
    private val scheduler: BackgroundScheduler,
    private val events: TaskEventLocalDataSource,
    private val timer: TimerRunLocalDataSource,
) : BackgroundTasksRepository {
    override fun observeEvents(task: DemoTask): Flow<List<TaskEvent>> = events.observeLatest(task).map { rows -> rows.mapNotNull { it.toDomain() } }

    override fun observeStatus(task: DemoTask): Flow<DemoTaskStatus> {
        val (type, key) = task.uniqueName()
        return scheduler.observe(type, key).map { it.toDemoStatus() }
    }

    override fun observeTimer(): Flow<TimerRun?> = timer.observe().map { it?.toDomain() }

    // The events are a log: a failed write leaves a gap in it, and the command's own result is what the caller gets.
    override suspend fun run(task: DemoTask, policy: UniquePolicy): EmptyResult<BackgroundTasksError> {
        val replacing = task == DemoTask.Unique && observeStatus(task).first().isActive()
        val result = task.enqueue(policy).mapError { it.toBackgroundTasksError() }
        events.record(task, result.toEvent(task, policy, replacing))
        return result
    }

    override suspend fun cancel(task: DemoTask): EmptyResult<BackgroundTasksError> {
        // Before the cancel, so a running attempt's "cancelled" comes after it.
        events.record(task, TaskEventKind.CancelRequested)
        val (type, key) = task.uniqueName()
        return scheduler.cancel(type, key).mapError { it.toBackgroundTasksError() }
    }

    override suspend fun clearHistory(): EmptyResult<BackgroundTasksError> = events.clear().flatMap { timer.clear() }.mapError { BackgroundTasksError.Data(it) }

    private suspend fun DemoTask.enqueue(policy: UniquePolicy): EmptyResult<ScheduleError> = when (this) {
        DemoTask.Once -> scheduler.enqueue(oneTime(this))

        DemoTask.Unique -> scheduler.enqueue(oneTime(this, policy = policy.toTaskPolicy()))

        DemoTask.WhenOnline -> scheduler.enqueue(oneTime(this, constraints = TaskConstraints.Connected))

        DemoTask.Flaky -> scheduler.enqueue(OneTimeTask(DemoTasks.Flaky, NoPayload))

        DemoTask.Broken -> scheduler.enqueue(OneTimeTask(DemoTasks.Broken, NoPayload))

        DemoTask.Timer -> scheduler.enqueue(OneTimeTask(DemoTasks.Timer, NoPayload))

        // A run now, next to the periodic one (a different name, so the periodic one keeps its schedule).
        DemoTask.Cleanup -> scheduler.enqueue(OneTimeTask(DemoTasks.Cleanup, NoPayload, uniqueKey = CLEANUP_NOW_KEY))
    }
}