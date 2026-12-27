package com.yandey.kmplate.core.navigation.route

import com.yandey.kmplate.core.navigation.NavRoute
import com.yandey.kmplate.core.navigation.SensitiveRoute
import kotlinx.serialization.Serializable

/** The private note sample: a screen only the phone's owner opens (ADR 0046). */
@Serializable // on the group too: subclassesOfSealed needs the sealed serializer
sealed interface PrivateNoteRoute : NavRoute {
    /** The note, closed at first. */
    @Serializable
    data object Home : PrivateNoteRoute, SensitiveRoute
}