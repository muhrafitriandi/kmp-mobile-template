# AppTheme, theme mode and dynamic color

Detail for **kmp-compose-components** [AppTheme, theme mode and dynamic color](../SKILL.md#apptheme-theme-mode-and-dynamic-color). The rules are summarized in `SKILL.md`; this file holds the live code and the details.

**[Project]** `AppTheme` (`core:designsystem`, `theme/AppTheme.kt`) is the only place that picks a color scheme:

```kotlin
// core/designsystem — theme/AppTheme.kt (live code)
enum class ThemeMode { SYSTEM, LIGHT, DARK }

fun ThemeMode.isDark(systemDark: Boolean): Boolean = when (this) {
    ThemeMode.SYSTEM -> systemDark
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    shimmerEffect: ShimmerEffect = ShimmerEffect.Sweep(),
    content: @Composable () -> Unit,
) {
    val dark = themeMode.isDark(systemDark = isSystemInDarkTheme())
    val colorScheme = (if (dynamicColor) dynamicColorScheme(dark) else null) ?: if (dark) DarkColors else LightColors
    CompositionLocalProvider(
        LocalExtendedColors provides if (dark) DarkExtendedColors else LightExtendedColors,
        LocalShimmerEffect provides shimmerEffect,
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = themeMotion(look = dark to dynamicColor),
            shapes = AppShapes,
            typography = AppTypography,
            content = content,
        )
    }
}

object AppTheme {
    /** Success, warning and info roles: M3 has no slots for them. */
    val extendedColors: ExtendedColors
        @Composable @ReadOnlyComposable
        get() = LocalExtendedColors.current

    /** How placeholders shimmer by default (`AppTheme(shimmerEffect = …)`). */
    val shimmerEffect: ShimmerEffect
        @Composable @ReadOnlyComposable
        get() = LocalShimmerEffect.current
}

@Composable
internal expect fun dynamicColorScheme(dark: Boolean): ColorScheme?
```

- **[KMP]** `dynamicColorScheme`'s `actual`s: on Android, API 31+ returns `dynamicDarkColorScheme` / `dynamicLightColorScheme(LocalContext.current)`, older versions `null`; on iOS it is always `null` (no wallpaper-based colors).

- **[Project]** The theme is **Material 3 Expressive** (`MaterialExpressiveTheme`, expressive motion), on the Material 3 version in the catalog.
- **[Project]** A theme change shows everywhere at once. Material fades the colors of some components (top bar, clickable list item, text field, tab) but not text and backgrounds, so quick changes left a dark bar over a light page. `themeMotion` (`theme/ThemeMotion.kt`) makes color changes instant in the frame that draws the new theme; all other motion stays. `ThemeSwitchUiTest` compares pixels: add a component that animates its own colors to it, and take the timing from `MaterialTheme.motionScheme`, never from a `tween` of your own.
- **[Project]** `:composeApp`'s `App()` wraps everything in `AppTheme(themeMode, dynamicColor)` from an `Appearance`, read through `AppearanceSource` (`core:presentation`, ADR 0013), so the shell depends on no feature. At most one feature binds the source (live: `SettingsAppearanceSource` in the settings sample, which maps the stored `ThemePreference` with `toThemeMode()`); with none, `AppearanceViewModel` follows the system. The settings file behind it is preloaded (`appSettingsPreload`, **kmp-data-layer** [Preloaded stores](../../kmp-data-layer/SKILL.md#preloaded-stores), ADR 0023): `AppShell` draws once the `LaunchGate` is open and Android keeps its splash screen until then, so the first frame already has the user's theme. `Theme.App`, the Android window theme behind it, follows day/night. The system bar icons follow the app's theme, not the system's: `AppShell` calls `SystemBarsFollowTheme(themeMode)` (Android: `enableEdgeToEdge` with the app's dark/light; iOS: the `overrideUserInterfaceStyle` of the app's window, left unset for `SYSTEM`, from the view controller `MainViewController` provides as `LocalHostViewController`: a UI test has none, and `UIApplication.sharedApplication` doesn't exist in a test binary), with the same `ThemeMode.isDark(systemDark)` rule `AppTheme` uses. Components never read settings themselves.
- **[KMP]** Dynamic color exists only on Android 12+; iOS always gets the generated scheme. Never assume dynamic colors in a design decision.
- **[Project]** Previews use `AppTheme(dynamicColor = false)` through `@PreviewWrapper(AppPreviewWrapper::class)`, never inline, so they show the spec's colors on every machine ([Previews — Every Distinct State, Always](../SKILL.md#previews--every-distinct-state-always)).
