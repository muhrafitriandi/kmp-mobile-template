package com.yandey.kmplate.core.notification

import com.yandey.kmplate.core.background.BackgroundTaskHandler
import com.yandey.kmplate.core.background.TaskContext
import com.yandey.kmplate.core.background.TaskDefinition
import com.yandey.kmplate.core.background.TaskOutcome
import com.yandey.kmplate.core.background.TaskType
import kotlinx.serialization.serializer
import org.koin.core.annotation.Factory

/** Persisted by type: never rename one after release. */
internal object NotificationTasks {
    val Show: TaskDefinition<AppNotification> = TaskDefinition(TaskType("notification.show"), serializer<AppNotification>())
    val RunAction: TaskDefinition<TappedAction> = TaskDefinition(TaskType("notification.action"), serializer<TappedAction>())
}

@Factory
internal class ShowNotificationHandler(
    private val tray: NotificationTray,
    private val pictures: NotificationPictures,
) : BackgroundTaskHandler<AppNotification> {
    override val definition = NotificationTasks.Show

    override suspend fun run(payload: AppNotification, context: TaskContext): TaskOutcome {
        tray.show(payload, pictures.kept(payload.id)) // turned off since it was scheduled: there is nothing left to do
        pictures.forget(payload.id)
        return TaskOutcome.Success
    }
}

@Factory
internal class RunActionHandler(private val actions: NotificationActions) : BackgroundTaskHandler<TappedAction> {
    override val definition = NotificationTasks.RunAction

    override suspend fun run(payload: TappedAction, context: TaskContext): TaskOutcome {
        actions.run(payload)
        return TaskOutcome.Success
    }
}