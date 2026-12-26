package com.yandey.kmplate.core.testing.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.ThemeMode

/** A setting of the user's phone that every screen has to work with. */
enum class UserSetting {
    /** Text at twice its size, Android's largest. */
    LARGE_TEXT,
    DARK_THEME,
    RIGHT_TO_LEFT,

    /** 320 dp wide: the smallest phones, and an app beside another one. */
    NARROW_WINDOW,
}

/** Names the states [checkInEveryUserSetting] draws. */
class UserSettingSamples internal constructor() {
    internal val samples = mutableListOf<Pair<String, @Composable () -> Unit>>()

    /** One state, usually a preview: `sample("empty") { OrdersHomeEmptyPreview() }`. */
    fun sample(name: String, content: @Composable () -> Unit) {
        samples += name to content
    }
}

/**
 * Draws each sample with each [UserSetting] and fails with every control (anything the user taps) that is cut off, whose label
 * is cut off, or that can't be reached by scrolling. On Android the accessibility checks run too, so the dark theme's contrast
 * is checked. Every text with a word broken in two or lines cut off fails too. A sample is drawn as a whole screen; with
 * [scrolls], for components, it may be higher than the screen.
 */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.checkInEveryUserSetting(scrolls: Boolean = false, samples: UserSettingSamples.() -> Unit) {
    val all = UserSettingSamples().apply(samples).samples
    require(all.isNotEmpty()) { "No samples" }
    var case by mutableStateOf(all.first() to UserSetting.entries.first())
    setContent {
        val (sample, setting) = case
        key(sample.first, setting) { WithUserSetting(setting, scrolls, sample.second) }
    }
    val problems = all.flatMap { sample ->
        UserSetting.entries.flatMap { setting ->
            case = sample to setting
            waitForIdle()
            (controlProblems() + textProblems()).map { "${sample.first}, $setting: $it" }
        }
    }
    if (problems.isNotEmpty()) throw AssertionError("${problems.size} problems with users' settings:\n" + problems.joinToString("\n"))
}

@Composable
private fun WithUserSetting(
    setting: UserSetting,
    scrolls: Boolean,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides if (setting == UserSetting.LARGE_TEXT) Density(density.density, LARGEST_FONT_SCALE) else density,
        LocalLayoutDirection provides if (setting == UserSetting.RIGHT_TO_LEFT) LayoutDirection.Rtl else LayoutDirection.Ltr,
    ) {
        AppTheme(themeMode = if (setting == UserSetting.DARK_THEME) ThemeMode.DARK else ThemeMode.LIGHT, dynamicColor = false) {
            Narrow(setting == UserSetting.NARROW_WINDOW) {
                Surface(if (scrolls) Modifier.verticalScroll(rememberScrollState()).heightIn(max = MAX_COMPONENT_HEIGHT) else Modifier) { content() }
            }
        }
    }
}

@Composable
private fun Narrow(narrow: Boolean, content: @Composable () -> Unit) {
    if (!narrow) return content()
    WindowOfSize(NARROWEST_WINDOW) {
        // Whatever is wider than the window is cut off, as on a phone of this width.
        Box(Modifier.wrapContentWidth().requiredWidth(NARROWEST_WINDOW.width).clipToBounds()) { content() }
    }
}

private const val LARGEST_FONT_SCALE = 2f
private val NARROWEST_WINDOW = DpSize(320.dp, 640.dp)
private val MAX_COMPONENT_HEIGHT = 4_000.dp