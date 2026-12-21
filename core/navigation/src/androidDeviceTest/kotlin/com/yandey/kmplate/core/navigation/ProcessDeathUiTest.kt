package com.yandey.kmplate.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.StateRestorationTester
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yandey.kmplate.core.testing.navigation.FakeRoute
import com.yandey.kmplate.core.testing.navigation.fakeRouteSerializers
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.matchers.shouldBe
import kotlin.test.Test

/**
 * Process death, as Android's "don't keep activities" causes it: only saved state survives, every object in memory
 * (ViewModels included) is built again. [StateRestorationTester] saves the composition's state, throws the
 * composition away and restores it; the [ViewModelStoreOwner] lives inside it, so its ViewModels go too.
 * Android only (`androidDeviceTest`): process death is an Android lifecycle, and Compose on iOS has no
 * [StateRestorationTester] (it throws `NotImplementedError`).
 */
@OptIn(ExperimentalTestApi::class)
class ProcessDeathUiTest {
    @Test
    fun theBackStackAndTheDetailScreen_areRestored_fromTheRouteAlone() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val created = mutableListOf<Long>()
        lateinit var navigator: Navigator
        val restoration = StateRestorationTester(this)
        restoration.setContent {
            val owner = remember { FreshViewModelStoreOwner() }
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                NavigationHost(startRoute = FakeRoute.Home, routeSerializers = fakeRouteSerializers) {
                    navigator = it
                    entry<FakeRoute.Home> { Marker("list") }
                    entry<FakeRoute.Detail> { route ->
                        // The detail ViewModel takes its argument from the route, the one thing that is saved.
                        val viewModel = viewModel { DetailViewModel(route.id).also { created += it.id } }
                        Marker("detail ${viewModel.id}")
                    }
                }
            }
        }
        runOnIdle { navigator.goTo(FakeRoute.Detail(id = 42)) }
        onNodeWithTag("detail 42").assertExists()

        restoration.emulateSaveAndRestore()

        onNodeWithTag("detail 42").assertExists()
        created shouldBe listOf(42L, 42L) // built again, not kept in memory
        runOnIdle { navigator.goBack() }
        onNodeWithTag("list").assertExists() // the stack under the detail came back too
    }

    @Test
    fun aResultSentBack_andNotReadYet_survivesProcessDeath() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val picked = ResultKey<String>("test.picked")
        val received = mutableListOf<String>()
        // The screen under starts reading only after the restore, so the result is still pending when the process dies.
        var reading by mutableStateOf(false)
        lateinit var navigator: Navigator
        val restoration = StateRestorationTester(this)
        restoration.setContent {
            NavigationHost(startRoute = FakeRoute.Home, routeSerializers = fakeRouteSerializers) { host ->
                navigator = host
                entry<FakeRoute.Home> {
                    if (reading) ObserveResults(host, picked) { result -> received += result }
                    Marker("form")
                }
                entry<FakeRoute.Detail> { Marker("picker") }
            }
        }
        runOnIdle { navigator.goTo(FakeRoute.Detail(id = 1)) }
        onNodeWithTag("picker").assertExists()
        runOnIdle { navigator.goBack(picked, "JP") }
        onNodeWithTag("form").assertExists()

        restoration.emulateSaveAndRestore()
        runOnIdle { reading = true }
        waitForIdle()

        received shouldBe listOf("JP")
    }

    /** A node to find by tag; `core:navigation` has no foundation (text) dependency. */
    @Composable
    private fun Marker(tag: String) = Layout(modifier = Modifier.testTag(tag)) { _, _ -> layout(0, 0) {} }

    private class DetailViewModel(val id: Long) : ViewModel()

    private class FreshViewModelStoreOwner : ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore()
    }
}