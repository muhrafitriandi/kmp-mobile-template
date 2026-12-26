package com.yandey.kmplate.appearance

import android.content.res.Configuration
import android.os.Build
import androidx.core.view.WindowCompat
import androidx.test.core.app.ActivityScenario
import com.yandey.kmplate.locale.LanguageTestActivity
import io.kotest.assertions.nondeterministic.eventually
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds

/** The bars of an app in the theme the phone is not in: [LanguageTestActivity] shows itself that way. */
class SystemBarsFollowThemeTest {
    /** Dark icons on each bar, and the veil Android can draw behind the navigation buttons. */
    private data class Bars(
        val darkStatusIcons: Boolean,
        val darkNavigationIcons: Boolean,
        val veil: Boolean,
    )

    private val LanguageTestActivity.bars: Bars
        get() = WindowCompat.getInsetsController(window, window.decorView).let {
            Bars(
                darkStatusIcons = it.isAppearanceLightStatusBars,
                darkNavigationIcons = it.isAppearanceLightNavigationBars,
                veil = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && window.isNavigationBarContrastEnforced,
            )
        }

    @Test
    fun theBars_keepTheAppsTheme_whenTheActivityHandlesAChangeItself() = runBlocking<Unit> {
        ActivityScenario.launch(LanguageTestActivity::class.java).use { screen ->
            lateinit var appsTheme: Bars
            screen.onActivity {
                val phoneIsDark = it.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
                appsTheme = Bars(darkStatusIcons = phoneIsDark, darkNavigationIcons = phoneIsDark, veil = false)
            }
            eventually(10.seconds) { screen.onActivity { it.bars shouldBe appsTheme } }

            // A new language arrives like this. Checked in the same step, before a frame could show other bars.
            screen.onActivity {
                it.window.decorView.dispatchConfigurationChanged(it.resources.configuration)
                it.bars shouldBe appsTheme
            }
        }
    }
}