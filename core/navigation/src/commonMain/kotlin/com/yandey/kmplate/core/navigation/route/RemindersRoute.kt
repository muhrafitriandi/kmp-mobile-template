package com.yandey.kmplate.core.navigation.route

import com.yandey.kmplate.core.navigation.NavRoute
import kotlinx.serialization.Serializable

/** The reminders sample: a notification that opens its screen (ADR 0045). */
@Serializable // on the group too: subclassesOfSealed needs the sealed serializer
sealed interface RemindersRoute : NavRoute {
    /** Sets a reminder. */
    @Serializable
    data object Home : RemindersRoute
}