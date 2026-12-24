package com.yandey.kmplate.core.navigation.route

import com.yandey.kmplate.core.navigation.NavRoute
import com.yandey.kmplate.core.navigation.SensitiveRoute
import kotlinx.serialization.Serializable

/** The registration sample's destinations: the form validation reference (ADR 0012). */
@Serializable // on the group too: subclassesOfSealed needs the sealed serializer
sealed interface RegistrationRoute : NavRoute {
    /** The create-profile form, with a password. */
    @Serializable
    data object CreateProfile : RegistrationRoute, SensitiveRoute

    /** Picks the profile's country and sends it back to the form ([selected] is the current choice, or null). */
    @Serializable
    data class PickCountry(val selected: String? = null) : RegistrationRoute
}