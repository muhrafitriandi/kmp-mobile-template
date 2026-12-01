package com.yandey.kmplate.core.navigation

import androidx.navigation3.runtime.NavKey

/**
 * Every destination of the app. Routes are grouped per feature in `route/` as a sealed interface, so one line in
 * [routeSerializersModule] registers a whole feature for back-stack restoration (kmp-navigation).
 */
interface NavRoute : NavKey