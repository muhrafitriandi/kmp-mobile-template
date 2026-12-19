package com.yandey.kmplate.core.navigation.route

import com.yandey.kmplate.core.navigation.NavRoute
import kotlinx.serialization.Serializable

/** The background-tasks sample's destinations. Routes carry ids, never domain models (kmp-navigation). */
@Serializable // on the group too: subclassesOfSealed needs the sealed serializer
sealed interface BackgroundTasksRoute : NavRoute {
    /** The task list, each task with what happened to it. */
    @Serializable
    data object Home : BackgroundTasksRoute
}