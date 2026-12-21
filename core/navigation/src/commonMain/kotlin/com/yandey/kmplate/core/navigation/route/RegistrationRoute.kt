package com.yandey.kmplate.core.navigation.route

import com.yandey.kmplate.core.navigation.NavRoute
import kotlinx.serialization.Serializable

/** The registration sample's destinations: the form validation reference (ADR 0012). */
@Serializable // on the group too: subclassesOfSealed needs the sealed serializer
sealed interface RegistrationRoute : NavRoute {
    /** The create-profile form. */
    @Serializable
    data object CreateProfile : RegistrationRoute

    /** Picks the profile's country and sends it back to the form ([selected] is the current choice, or null). */
    @Serializable
    data class PickCountry(val selected: String? = null) : RegistrationRoute
}