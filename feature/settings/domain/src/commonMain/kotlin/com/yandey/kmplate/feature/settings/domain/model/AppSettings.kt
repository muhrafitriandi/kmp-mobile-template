package com.yandey.kmplate.feature.settings.domain.model

/** How the app looks. Defaults are what a fresh install shows. */
data class AppSettings(
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val dynamicColor: Boolean = true,
)

/** Light or dark. The design system's `ThemeMode` is a UI type; presentation maps this one onto it. */
enum class ThemePreference { SYSTEM, LIGHT, DARK }