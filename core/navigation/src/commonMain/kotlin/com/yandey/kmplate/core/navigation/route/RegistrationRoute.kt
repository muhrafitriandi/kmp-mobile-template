package com.yandey.kmplate.core.navigation.route

import com.yandey.kmplate.core.navigation.NavRoute
import kotlinx.serialization.Serializable

/** The registration sample's destinations: the form validation reference (ADR 0012). */
@Serializable // on the group too: subclassesOfSealed needs the sealed serializer
public sealed interface RegistrationRoute : NavRoute {
    /** The create-profile form. */
    @Serializable
    public data object CreateProfile : RegistrationRoute
}