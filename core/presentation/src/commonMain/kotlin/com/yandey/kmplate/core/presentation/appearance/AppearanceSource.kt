package com.yandey.kmplate.core.presentation.appearance

import androidx.compose.runtime.Immutable
import com.yandey.kmplate.core.designsystem.theme.ThemeMode
import kotlinx.coroutines.flow.StateFlow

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
 * binds it (live: the settings sample, from the stored choice); with none, the app follows the system. Until the stored
 * choice is read the value is null, and the app draws its first frame only once it is known, with a time limit (ADR 0023):
 * a user who chose dark never sees the light theme first.
 */
interface AppearanceSource {
    /** The current appearance, or null until it is known (the store isn't read yet). */
    val appearance: StateFlow<Appearance?>
}