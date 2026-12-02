package com.yandey.kmplate

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.composeapp.generated.resources.Res
import com.yandey.kmplate.composeapp.generated.resources.app_home_title
import org.jetbrains.compose.resources.getString
import kotlin.test.Test

/** Sample UI test: runs on a device (`connectedAndroidDeviceTest`) and the iOS simulator, never on the host JVM (`*UiTest`). */
@OptIn(ExperimentalTestApi::class)
class AppUiTest {
    @Test
    fun app_showsTheStartRouteScreen() = runComposeUiTest {
        setContent { App() }

        // Read the same resource the screen shows, never a copied literal.
        onNodeWithText(getString(Res.string.app_home_title)).assertIsDisplayed()
    }
}