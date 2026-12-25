package com.yandey.kmplate.core.designsystem.layout

import android.os.Build
import android.view.Window
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import com.yandey.kmplate.core.designsystem.component.BottomSheet
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlin.math.abs
import kotlin.test.Test

/** Android's navigation bar in the app's colors: over a screen and over a bottom sheet. */
@OptIn(ExperimentalTestApi::class)
class NavigationBarUiTest {
    @Test
    fun aScreensContent_endsAboveTheNavigationBar_soTheThemesBackgroundIsBehindIt() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var bar: Dp = 0.dp
        var padding: PaddingValues? = null
        setContent {
            val activity = LocalActivity.current as ComponentActivity
            activity.enableEdgeToEdge()
            bar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            AppTheme(dynamicColor = false) {
                Box(Modifier.fillMaxSize().testTag(SCREEN)) {
                    ScreenScaffold(topBar = {}) { contentPadding ->
                        padding = contentPadding
                        Box(Modifier.fillMaxSize().testTag(CONTENT))
                    }
                }
            }
        }
        waitForIdle()

        val contentEnd = onNodeWithTag(CONTENT).getUnclippedBoundsInRoot().bottom
        val screenEnd = onNodeWithTag(SCREEN).getUnclippedBoundsInRoot().bottom
        (abs((screenEnd - contentEnd - bar).value) < 1f) shouldBe true
        padding.shouldNotBeNull().calculateBottomPadding() shouldBe 0.dp
    }

    @Test
    fun aSheet_getsNoVeilOverItsNavigationBar() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var window: Window? = null
        setContent {
            AppTheme(dynamicColor = false) {
                BottomSheet(onDismissRequest = {}) {
                    window = (LocalView.current.parent as DialogWindowProvider).window
                    Text("Share trip")
                }
            }
        }
        waitForIdle()

        val sheetWindow = window.shouldNotBeNull()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) sheetWindow.isNavigationBarContrastEnforced shouldBe false
    }

    private companion object {
        const val SCREEN = "screen"
        const val CONTENT = "content"
    }
}