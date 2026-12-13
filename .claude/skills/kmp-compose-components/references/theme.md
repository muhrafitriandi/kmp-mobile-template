# AppTheme, theme mode and dynamic color

Detail for **kmp-compose-components** [AppTheme, theme mode and dynamic color](../SKILL.md#apptheme-theme-mode-and-dynamic-color). The rules are summarized in `SKILL.md`; this file holds the live code and the details.

**[Project]** `AppTheme` (`core:designsystem`, `theme/AppTheme.kt`) is the only place that picks a color scheme:

```kotlin
// core/designsystem — theme/AppTheme.kt (live code)
public enum class ThemeMode { SYSTEM, LIGHT, DARK }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
public fun AppTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = (if (dynamicColor) dynamicColorScheme(dark) else null) ?: if (dark) DarkColors else LightColors
    CompositionLocalProvider(LocalExtendedColors provides if (dark) DarkExtendedColors else LightExtendedColors) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            shapes = AppShapes,
            typography = AppTypography,
            content = content,
        )
    }
}

public object AppTheme {
    /** Success, warning and info roles: M3 has no slots for them. */
    public val extendedColors: ExtendedColors
        @Composable @ReadOnlyComposable
        get() = LocalExtendedColors.current
}

@Composable
internal expect fun dynamicColorScheme(dark: Boolean): ColorScheme?
```

- **[KMP]** `dynamicColorScheme`'s `actual`s: on Android, API 31+ returns `dynamicDarkColorScheme` / `dynamicLightColorScheme(LocalContext.current)`, older versions `null`; on iOS it is always `null` (no wallpaper-based colors).

- **[Project]** The theme is **Material 3 Expressive** (`MaterialExpressiveTheme`, expressive motion), on the Material 3 version in the catalog.
- **[Project]** `:composeApp`'s `App()` wraps everything in `AppTheme(themeMode, dynamicColor)` from an `Appearance`, read through `AppearanceSource` (`core:presentation`, ADR 0013), so the shell depends on no feature. At most one feature binds the source (live: `SettingsAppearanceSource` in the settings sample, which maps the stored `ThemePreference` with `toThemeMode()`); with none, `AppearanceViewModel` follows the system. `App()` draws from the first frame with the source's current value: until the store is read that is a fresh install's default (follow the system), so a user who picked a theme against the system's can see it switch once, a frame or two after launch, usually behind the splash screen. Components never read settings themselves.
- **[KMP]** Dynamic color exists only on Android 12+; iOS always gets the generated scheme. Never assume dynamic colors in a design decision.
- **[Project]** Previews use `AppTheme(dynamicColor = false)` through `@PreviewWrapper(AppPreviewWrapper::class)`, never inline, so they show the spec's colors on every machine ([Previews — Every Distinct State, Always](../SKILL.md#previews--every-distinct-state-always)).
