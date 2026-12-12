package com.yandey.kmplate.core.navigation.route

import com.yandey.kmplate.core.navigation.NavRoute
import kotlinx.serialization.Serializable

/** The registration sample's destinations: the form validation reference (ADR 0012). */
@Serializable // on the group too: subclassesOfSealed needs the sealed serializer
sealed interface RegistrationRoute : NavRoute {
    @Serializable
    data object CreateProfile : RegistrationRoute
}