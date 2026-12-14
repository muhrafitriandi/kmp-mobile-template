package com.yandey.kmplate.core.navigation.route

import com.yandey.kmplate.core.navigation.NavRoute
import kotlinx.serialization.Serializable

/** The settings feature's destinations. Routes carry ids, never domain models (kmp-navigation). */
@Serializable // on the group too: subclassesOfSealed needs the sealed serializer
sealed interface SettingsRoute : NavRoute {
    /** The settings screen. */
    @Serializable
    data object Home : SettingsRoute
}