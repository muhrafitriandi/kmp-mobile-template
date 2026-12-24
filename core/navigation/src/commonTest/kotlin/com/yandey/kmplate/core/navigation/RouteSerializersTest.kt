package com.yandey.kmplate.core.navigation
import com.yandey.kmplate.core.navigation.route.ArticlesRoute
import com.yandey.kmplate.core.navigation.route.BackgroundTasksRoute
import com.yandey.kmplate.core.navigation.route.PublishersRoute
import com.yandey.kmplate.core.navigation.route.RegistrationRoute
import com.yandey.kmplate.core.navigation.route.SettingsRoute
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
        // Add each new route group here when it is added to routeSerializersModule.
        val routes: List<NavRoute> = listOf(
            PublishersRoute.Home, // sample:publishers
            BackgroundTasksRoute.Home, // sample:backgroundtasks
            SettingsRoute.Home, // sample:settings
            ArticlesRoute.List, // sample:articles
            ArticlesRoute.OnlineList, // sample:articles
            ArticlesRoute.Detail(articleId = 41_033), // sample:articles
            RegistrationRoute.CreateProfile, // sample:registration
            // shell:articles ShellRoute.Home,
        )

        routes.forEach { route -> json.decodeFromString(routeSerializer, json.encodeToString(routeSerializer, route)) shouldBe route }
    }

    @Test
    fun aRouteOutsideTheRegisteredGroups_failsInsteadOfBeingSilentlyDropped() {
        shouldThrow<SerializationException> { json.encodeToString(routeSerializer, UnregisteredRoute) }
    }
}