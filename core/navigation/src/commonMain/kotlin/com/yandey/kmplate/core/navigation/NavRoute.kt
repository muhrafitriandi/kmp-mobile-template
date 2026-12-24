package com.yandey.kmplate.core.navigation

import androidx.navigation3.runtime.NavKey

/**
 * Every destination of the app. Routes are grouped per feature in `route/` as a sealed interface, so one line in
 * [routeSerializersModule] registers a whole feature for back-stack restoration (kmp-navigation).
 */
interface NavRoute : NavKey

/**
 * A destination that shows something others must not see: a password, a card, a balance. While it is on
 * screen, the transitions to and from it included, the app refuses screenshots and screen recording (Android), hides its
 * preview in the app switcher (both), and ignores taps through another app's window (Android). iOS has no way to refuse a screenshot.
 */
interface SensitiveRoute : NavRoute

/**
 * The route's type for logs and crash breadcrumbs, e.g. `ArticlesRoute.Detail`: never its arguments, which can hold ids or
 * personal data.
 */
fun NavRoute.breadcrumb(): String = this::class.qualifiedName.orEmpty().split('.').dropWhile { it.first().isLowerCase() }.joinToString(".")