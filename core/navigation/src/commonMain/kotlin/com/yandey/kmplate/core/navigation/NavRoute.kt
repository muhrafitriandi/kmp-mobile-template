package com.yandey.kmplate.core.navigation

import androidx.navigation3.runtime.NavKey

/**
 * Every destination of the app. Routes are grouped per feature in `route/` as a sealed interface, so one line in
 * [routeSerializersModule] registers a whole feature for back-stack restoration (kmp-navigation).
 */
public interface NavRoute : NavKey

/**
 * The route's type for logs and crash breadcrumbs, e.g. `ArticlesRoute.Detail`: never its arguments, which can hold ids or
 * personal data.
 */
public fun NavRoute.breadcrumb(): String = this::class.qualifiedName.orEmpty().split('.').dropWhile { it.first().isLowerCase() }.joinToString(".")