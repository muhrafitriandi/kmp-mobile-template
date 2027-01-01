package com.yandey.kmplate.core.navigation.route

import com.yandey.kmplate.core.navigation.NavRoute
import kotlinx.serialization.Serializable

/** The reports sample: a flow of several screens over one draft (kmp-navigation, "A flow of several screens"). */
@Serializable // on the group too: subclassesOfSealed needs the sealed serializer
sealed interface ReportsRoute : NavRoute {
    /** The first step: what the report is about. */
    @Serializable
    data object Topic : ReportsRoute

    /** The second step: what happened. */
    @Serializable
    data object Details : ReportsRoute

    /** The last step: everything once more, and sending it. */
    @Serializable
    data object Review : ReportsRoute
}