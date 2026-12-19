package com.yandey.kmplate.feature.backgroundtasks.data.repository

import com.yandey.kmplate.core.background.BackgroundScheduler
import com.yandey.kmplate.core.background.ExistingTaskPolicy
import com.yandey.kmplate.core.background.NoPayload
import com.yandey.kmplate.core.background.OneTimeTask
import com.yandey.kmplate.core.background.ScheduleError
import com.yandey.kmplate.core.background.TaskConstraints
import com.yandey.kmplate.core.background.TaskType
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.flatMap
import com.yandey.kmplate.core.common.result.mapError
import com.yandey.kmplate.feature.backgroundtasks.data.background.DemoPayload
import com.yandey.kmplate.feature.backgroundtasks.data.background.DemoTasks
import com.yandey.kmplate.feature.backgroundtasks.data.local.TaskRunLocalDataSource
import com.yandey.kmplate.feature.backgroundtasks.data.local.TimerRunLocalDataSource
import com.yandey.kmplate.feature.backgroundtasks.data.mapper.toBackgroundTasksError
import com.yandey.kmplate.feature.backgroundtasks.data.mapper.toDemoStatus
import com.yandey.kmplate.feature.backgroundtasks.data.mapper.toDomain
import com.yandey.kmplate.feature.backgroundtasks.domain.model.BackgroundTasksError
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTask
import com.yandey.kmplate.feature.backgroundtasks.domain.model.DemoTaskStatus
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TaskRun
import com.yandey.kmplate.feature.backgroundtasks.domain.model.TimerRun
import com.yandey.kmplate.feature.backgroundtasks.domain.model.UniquePolicy
import com.yandey.kmplate.feature.backgroundtasks.domain.repository.BackgroundTasksRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single
import kotlin.time.Duration.Companion.seconds

/** Each sample task is one unique name, so its status can be observed; the log is what the handlers wrote. */
@Single
internal class BackgroundTasksRepositoryImpl(
    private val scheduler: BackgroundScheduler,
    private val log: TaskRunLocalDataSource,
    private val timer: TimerRunLocalDataSource,
) : BackgroundTasksRepository {
    override fun observeRuns(): Flow<List<TaskRun>> = log.observeLatest().map { rows -> rows.mapNotNull { it.toDomain() } }

    override fun observeStatus(task: DemoTask): Flow<DemoTaskStatus> {
        val (type, key) = task.uniqueName()
        return scheduler.observe(type, key).map { it.toDemoStatus() }
    }

    override fun observeTimer(): Flow<TimerRun?> = timer.observe().map { it?.toDomain() }

    override suspend fun run(task: DemoTask, policy: UniquePolicy): EmptyResult<BackgroundTasksError> = task.enqueue(policy).mapError { it.toBackgroundTasksError() }

    override suspend fun cancel(task: DemoTask): EmptyResult<BackgroundTasksError> {
        val (type, key) = task.uniqueName()
        return scheduler.cancel(type, key).mapError { it.toBackgroundTasksError() }
    }

    override suspend fun clearRuns(): EmptyResult<BackgroundTasksError> = log.clear().flatMap { timer.clear() }.mapError { BackgroundTasksError.Data(it) }

    private suspend fun DemoTask.enqueue(policy: UniquePolicy): EmptyResult<ScheduleError> = when (this) {
        DemoTask.Once -> scheduler.enqueue(oneTime(this))

        DemoTask.Unique -> scheduler.enqueue(oneTime(this, policy = policy.toTaskPolicy(), delaySeconds = UNIQUE_DELAY_SECONDS))

        DemoTask.WhenOnline -> scheduler.enqueue(oneTime(this, constraints = TaskConstraints.Connected, delaySeconds = ONLINE_DELAY_SECONDS))

        DemoTask.Flaky -> scheduler.enqueue(OneTimeTask(DemoTasks.Flaky, NoPayload))

        DemoTask.Broken -> scheduler.enqueue(OneTimeTask(DemoTasks.Broken, NoPayload))

        DemoTask.Timer -> scheduler.enqueue(OneTimeTask(DemoTasks.Timer, NoPayload))

        // A run now, next to the periodic one (a different name, so the periodic one keeps its schedule).
        DemoTask.Cleanup -> scheduler.enqueue(OneTimeTask(DemoTasks.Cleanup, NoPayload, uniqueKey = CLEANUP_NOW_KEY))
    }

    private fun oneTime(
        task: DemoTask,
        policy: ExistingTaskPolicy = ExistingTaskPolicy.Keep,
        constraints: TaskConstraints = TaskConstraints.None,
        delaySeconds: Int = 0,
    ) = OneTimeTask(
        DemoTasks.OneTime,
        DemoPayload(task.name),
        uniqueKey = task.name.lowercase(),
        policy = policy,
        constraints = constraints,
        initialDelay = delaySeconds.seconds,
    )

    /** The unique name each task is scheduled and observed under. */
    private fun DemoTask.uniqueName(): Pair<TaskType, String?> = when (this) {
        DemoTask.Once, DemoTask.Unique, DemoTask.WhenOnline -> DemoTasks.OneTime.type to name.lowercase()
        DemoTask.Flaky -> DemoTasks.Flaky.type to null
        DemoTask.Broken -> DemoTasks.Broken.type to null
        DemoTask.Timer -> DemoTasks.Timer.type to null
        DemoTask.Cleanup -> DemoTasks.Cleanup.type to null
    }

    private fun UniquePolicy.toTaskPolicy(): ExistingTaskPolicy = when (this) {
        UniquePolicy.Keep -> ExistingTaskPolicy.Keep
        UniquePolicy.Replace -> ExistingTaskPolicy.Replace
    }

    private companion object {
        /** Long enough to tap "Keep" or "Replace" while the first one waits. */
        const val UNIQUE_DELAY_SECONDS = 20
        const val ONLINE_DELAY_SECONDS = 30
        const val CLEANUP_NOW_KEY = "now"
    }
}