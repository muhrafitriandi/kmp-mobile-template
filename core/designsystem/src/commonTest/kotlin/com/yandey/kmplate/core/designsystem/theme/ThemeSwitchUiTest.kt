package com.yandey.kmplate.core.designsystem.theme

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.designsystem.component.BottomNavBar
import com.yandey.kmplate.core.designsystem.component.InputField
import com.yandey.kmplate.core.designsystem.component.InputFieldStyle
import com.yandey.kmplate.core.designsystem.component.LabeledCheckbox
import com.yandey.kmplate.core.designsystem.component.LabeledRadioButton
import com.yandey.kmplate.core.designsystem.component.LabeledSwitch
import com.yandey.kmplate.core.designsystem.component.ListRow
import com.yandey.kmplate.core.designsystem.component.NavItem
import com.yandey.kmplate.core.designsystem.component.SegmentedControl
import com.yandey.kmplate.core.designsystem.component.TabBar
import com.yandey.kmplate.core.designsystem.component.TabItem
import com.yandey.kmplate.core.designsystem.component.TopBar
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlin.test.Test

/**
 * KMP-6302: with quick taps on the theme choice, the top bar and the list rows showed the old theme while the rest of the
 * screen showed the new one. The frame that draws the new theme must draw it everywhere.
 */
@OptIn(ExperimentalTestApi::class)
class ThemeSwitchUiTest {
    private var mode by mutableStateOf(ThemeMode.LIGHT)

    @Test
    fun aThemeChange_showsInEveryComponent_inItsFirstFrame() = themeChangesWithin(frames = 1) { Components() }

    /** The thin line under a filled field may be one frame behind: M3 draws it, and has no way to change it at once. */
    @Test
    fun aThemeChange_showsInAFilledField_withoutAFade() = themeChangesWithin(frames = 2) {
        InputField(value = "Ada", onValueChange = {}, label = "Name")
    }

    private fun themeChangesWithin(frames: Int, content: @Composable () -> Unit) = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent {
            AppTheme(themeMode = mode, dynamicColor = false) { Surface(Modifier.testTag(SCREEN)) { Column { content() } } }
        }
        val atRest = listOf(ThemeMode.LIGHT, ThemeMode.DARK).associateWith { theme ->
            mode = theme
            waitForIdle()
            rows()
        }
        atRest.getValue(ThemeMode.LIGHT) shouldNotBe atRest.getValue(ThemeMode.DARK)

        mainClock.autoAdvance = false
        repeat(QUICK_CHANGES) { change ->
            mode = if (mode == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
            repeat(frames) { mainClock.advanceTimeByFrame() }

            val shown = rows()
            val behind = atRest.getValue(mode).indices.filter { shown[it] != atRest.getValue(mode)[it] }
            withClue("change $change to $mode, pixel rows in another color") { behind shouldBe emptyList() }
        }
    }

    /** The picture, one hash per row of pixels, so a failure says how high on the screen it is. */
    private fun ComposeUiTest.rows(): List<Int> {
        val pixels = onNodeWithTag(SCREEN).captureToImage().toPixelMap()
        return (0 until pixels.height).map { y -> (0 until pixels.width).map { x -> pixels[x, y] }.hashCode() }
    }

    /** The components whose colors Material fades, and some it doesn't. */
    @Composable
    private fun Components() {
        TopBar(title = "Settings", navigationIcon = AppIcons.ArrowBack)
        TopBar(title = "Scrolled", scrolled = true)
        ListRow(headline = "Language", overline = "App", supportingText = "English", onClick = {}, leadingContent = { Icon(AppIcons.Search, contentDescription = null) })
        ListRow(headline = "Unavailable", supportingText = "Disabled", onClick = {}, enabled = false)
        InputField(value = "Ada", onValueChange = {}, label = "Name", style = InputFieldStyle.Outlined)
        LabeledCheckbox(label = "Remember me", onClick = {}, state = ToggleableState.On)
        LabeledRadioButton(label = "Email", onClick = {}, selected = true)
        LabeledSwitch(label = "Wallpaper colors", checked = true, onCheckedChange = {})
        SegmentedControl(options = listOf("Light", "Dark"), selected = setOf(0), onSelectionChange = {})
        TabBar(tabs = listOf(TabItem("News"), TabItem("Saved")), selectedIndex = 0, onTabSelected = {})
        BottomNavBar(items = listOf(NavItem("Home", AppIcons.Search), NavItem("Saved", AppIcons.Bookmark)), selectedIndex = 0, onItemSelected = {})
    }

    private companion object {
        const val SCREEN = "screen"
        const val QUICK_CHANGES = 6
    }
}