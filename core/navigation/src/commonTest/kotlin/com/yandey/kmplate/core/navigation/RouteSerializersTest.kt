package com.yandey.kmplate.core.navigation

import com.yandey.kmplate.core.navigation.route.HomeRoute
import kotlinx.serialization.PolymorphicSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class RouteSerializersTest {
    private val routeSerializer = PolymorphicSerializer(NavRoute::class)
    private val json = Json { serializersModule = routeSerializersModule }

    private data object UnregisteredRoute : NavRoute

    @Test
    fun everyRouteOfAFeatureGroup_survivesARoundTrip() {
        // Add each new route group here when it is added to routeSerializersModule.
        val routes: List<NavRoute> = listOf(HomeRoute.Home)

        routes.forEach { route -> assertEquals(route, json.decodeFromString(routeSerializer, json.encodeToString(routeSerializer, route))) }
    }

    @Test
    fun aRouteOutsideTheRegisteredGroups_failsInsteadOfBeingSilentlyDropped() {
        assertFailsWith<SerializationException> { json.encodeToString(routeSerializer, UnregisteredRoute) }
    }
}