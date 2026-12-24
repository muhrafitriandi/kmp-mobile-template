package com.yandey.kmplate.core.testing.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.EntryProviderScope
import com.yandey.kmplate.core.designsystem.component.PillButton
import com.yandey.kmplate.core.navigation.NavRoute
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.navigation.SensitiveRoute
import com.yandey.kmplate.core.navigation.deeplink.DeepLinkParser
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclassesOfSealed

/*
 * A small stand-in feature for the app shell's own tests: navigation, the back stack's restoration after process
 * death and deep links. They run on it instead of a sample feature, so they keep working after `remove-samples.sh`.
 * Wire it like a real feature: `NavigationHost(startRoute = FakeRoute.Home, deepLinkParsers = listOf(fakeDeepLinks),
 * routeSerializers = fakeRouteSerializers) { fakeEntries(it) }`.
 */

/** The fake feature's routes: a home screen, a detail screen with an argument and a sensitive screen. */
@Serializable
sealed interface FakeRoute : NavRoute {
    @Serializable
    data object Home : FakeRoute

    @Serializable
    data class Detail(val id: Long) : FakeRoute

    /** A screen others must not see. */
    @Serializable
    data object Secret : FakeRoute, SensitiveRoute
}

/** Registers [FakeRoute] for saving and restoring the back stack (`NavigationHost(routeSerializers = …)`). */
@OptIn(ExperimentalSerializationApi::class)
val fakeRouteSerializers: SerializersModule = SerializersModule {
    polymorphic(NavRoute::class) {
        subclassesOfSealed<FakeRoute>()
    }
}

/** The scheme and host of the fake feature's links: `test://fake/detail/<id>`. */
const val FAKE_DEEP_LINK_SCHEME = "test"
const val FAKE_DEEP_LINK_HOST = "fake"

/** The link to the detail of [id], which opens Home with Detail([id]) on top. */
fun fakeDetailLink(id: Long): String = "$FAKE_DEEP_LINK_SCHEME://$FAKE_DEEP_LINK_HOST/detail/$id"

/** `test://fake/detail/<id>` → Home, Detail(id). Anything else isn't the fake feature's (or is malformed): `null`. */
val fakeDeepLinks: DeepLinkParser = DeepLinkParser { link ->
    val id = link.path.takeIf { link.scheme == FAKE_DEEP_LINK_SCHEME && link.host == FAKE_DEEP_LINK_HOST && it.size == 2 && it[0] == "detail" }
        ?.get(1)
        ?.toLongOrNull()
    id?.let { listOf(FakeRoute.Home, FakeRoute.Detail(it)) }
}

/**
 * The fake feature's screens: Home (`"Fake home"`, a button `"Open detail 1"`), Detail (`"Fake detail <id>"`, a button
 * `"Back"`) and Secret (`"Fake secret"`, a button `"Back"`).
 */
fun EntryProviderScope<NavRoute>.fakeEntries(navigator: Navigator) {
    entry<FakeRoute.Home> {
        FakeScreen(title = "Fake home", action = "Open detail 1") { navigator.goTo(FakeRoute.Detail(id = 1)) }
    }
    entry<FakeRoute.Detail> { route ->
        FakeScreen(title = "Fake detail ${route.id}", action = "Back") { navigator.goBack() }
    }
    entry<FakeRoute.Secret> {
        FakeScreen(title = "Fake secret", action = "Back") { navigator.goBack() }
    }
}

@Composable
private fun FakeScreen(
    title: String,
    action: String,
    onAction: () -> Unit,
) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title)
        PillButton(text = action, onClick = onAction)
    }
}