package com.yandey.kmplate.core.navigation.route

import com.yandey.kmplate.core.navigation.NavRoute
import kotlinx.serialization.Serializable

/** Placeholder start destination until the articles feature replaces it (roadmap Phase 9). */
@Serializable // on the group too: subclassesOfSealed needs the sealed serializer
sealed interface HomeRoute : NavRoute {
    @Serializable
    data object Home : HomeRoute
}