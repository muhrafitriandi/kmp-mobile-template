package com.yandey.kmplate.feature.articles.data.background

import com.yandey.kmplate.core.background.NoPayload
import com.yandey.kmplate.core.background.PeriodicTask
import com.yandey.kmplate.core.background.TaskConstraints
import com.yandey.kmplate.core.background.TaskDefinition
import com.yandey.kmplate.core.background.TaskType
import kotlinx.serialization.serializer
import org.koin.core.annotation.Single
import kotlin.time.Duration.Companion.hours

/** The articles' background work. Persisted by type: never rename one after release. */
internal object ArticleTasks {
    /** Refreshes the list when it is stale, so it is fresh when the user comes back. */
    val Refresh: TaskDefinition<NoPayload> = TaskDefinition(TaskType("articles.refresh"), serializer<NoPayload>())

    /** About every 6 hours: a lower bound on both platforms, never a promise. */
    val REFRESH_EVERY = 6.hours
}

/** Declared, not scheduled from a call site: `BackgroundWork.start()` schedules it again at every launch. */
@Single
internal class ArticlesRefreshTask : PeriodicTask by PeriodicTask(ArticleTasks.Refresh, every = ArticleTasks.REFRESH_EVERY, constraints = TaskConstraints.Connected)