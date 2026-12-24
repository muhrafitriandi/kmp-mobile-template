package com.yandey.kmplate.core.testing.navigation

import com.yandey.kmplate.core.navigation.NavRoute
import com.yandey.kmplate.core.navigation.deeplink.resolveDeepLink
import io.kotest.matchers.shouldBe
import kotlinx.serialization.PolymorphicSerializer
import kotlinx.serialization.json.Json
import kotlin.test.Test

class FakeFeatureTest {
    @Test
    fun theDetailLink_opensHome_withTheDetailOnTop() {
        resolveDeepLink(fakeDetailLink(id = 7), listOf(fakeDeepLinks), startRoute = FakeRoute.Home) shouldBe listOf(FakeRoute.Home, FakeRoute.Detail(id = 7))
    }

    @Test
    fun anotherHost_aBadId_orAnExtraSegment_isNotTheFakeFeaturesLink() {
        listOf("test://other/detail/7", "test://fake/detail/seven", "test://fake/detail/7/more", "https://fake/detail/7").forEach { url ->
            resolveDeepLink(url, listOf(fakeDeepLinks), startRoute = FakeRoute.Home) shouldBe listOf(FakeRoute.Home)
        }
    }

    @Test
    fun everyFakeRoute_survivesSaving_throughItsSerializers() {
        val json = Json { serializersModule = fakeRouteSerializers }
        val serializer = PolymorphicSerializer(NavRoute::class)
        listOf(FakeRoute.Home, FakeRoute.Detail(id = 41_033), FakeRoute.Secret).forEach { route ->
            json.decodeFromString(serializer, json.encodeToString(serializer, route)) shouldBe route
        }
    }
}