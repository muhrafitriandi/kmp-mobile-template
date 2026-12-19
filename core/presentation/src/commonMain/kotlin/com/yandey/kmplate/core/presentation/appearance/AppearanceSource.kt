package com.yandey.kmplate.core.presentation.appearance

import androidx.compose.runtime.Immutable
import com.yandey.kmplate.core.designsystem.theme.ThemeMode
import kotlinx.coroutines.flow.Flow

/**
 * How the whole app looks: what `App()` passes to `AppTheme`. The defaults follow the system (ADR 0013).
 *
 * @property themeMode Light, dark, or follow the system.
 * @property dynamicColor Whether to use the wallpaper-based colors where the platform has them (Android 12+).
 */
@Immutable
data class Appearance(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
)

/**
 * Where the app's [Appearance] comes from, so the shell never depends on a feature (ADR 0013, review F-3). At most one feature
 * binds it (live: the settings sample, from the stored choice); with none, the app follows the system. The store behind it
 * is preloaded (ADR 0023), so once the shell draws, [appearance] gives the stored value at once to a new collector.
 */
interface AppearanceSource {
    /** The appearance, then every change. Built on the store's flow with no dispatcher switch, so its first value is immediate. */
    val appearance: Flow<Appearance>
}