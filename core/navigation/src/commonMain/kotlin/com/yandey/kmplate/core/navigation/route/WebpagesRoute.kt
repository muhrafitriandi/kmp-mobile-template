package com.yandey.kmplate.core.navigation.route

import com.yandey.kmplate.core.navigation.NavRoute
import kotlinx.serialization.Serializable

/** The web pages sample's destinations (ADR 0035). Routes carry ids, never domain models (kmp-navigation). */
@Serializable // on the group too: subclassesOfSealed needs the sealed serializer
sealed interface WebpagesRoute : NavRoute {
    /** The choice between the two pages. */
    @Serializable
    data object Home : WebpagesRoute

    /** A website inside the app. */
    @Serializable
    data object Site : WebpagesRoute

    /** A page that ships with the app and talks to it. */
    @Serializable
    data object Feedback : WebpagesRoute
}