package com.yandey.kmplate.feature.backgroundtasks.domain.model

import kotlin.time.Instant

/** One attempt of a [DemoTask], as its handler recorded it. */
data class TaskRun(
    val id: Long,
    val task: DemoTask,
    val attempt: Int,
    val outcome: RunOutcome,
    val finishedAt: Instant,
)

/** How an attempt ended. */
enum class RunOutcome { Succeeded, Retried, Failed, Cancelled }