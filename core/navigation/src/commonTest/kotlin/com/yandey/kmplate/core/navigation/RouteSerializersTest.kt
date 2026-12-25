package com.yandey.kmplate.core.navigation
import com.yandey.kmplate.core.testing.navigation.appRoutes
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import kotlinx.serialization.PolymorphicSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlin.test.Test

class RouteSerializersTest {
    private val routeSerializer = PolymorphicSerializer(NavRoute::class)
    private val json = Json { serializersModule = routeSerializersModule }

    private data object UnregisteredRoute : NavRoute

    @Test
    fun everyRouteOfAFeatureGroup_survivesARoundTrip() {
        appRoutes.forEach { route -> json.decodeFromString(routeSerializer, json.encodeToString(routeSerializer, route)) shouldBe route }
    }

    @Test
    fun aRouteOutsideTheRegisteredGroups_failsInsteadOfBeingSilentlyDropped() {
        shouldThrow<SerializationException> { json.encodeToString(routeSerializer, UnregisteredRoute) }
    }
}