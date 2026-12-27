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
}

@Factory
internal class ShowNotificationHandler(private val tray: NotificationTray) : BackgroundTaskHandler<AppNotification> {
    override val definition = NotificationTasks.Show

    override suspend fun run(payload: AppNotification, context: TaskContext): TaskOutcome {
        tray.show(payload) // turned off since it was scheduled: there is nothing left to do
        return TaskOutcome.Success
    }
}