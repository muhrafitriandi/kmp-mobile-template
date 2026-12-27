package com.yandey.kmplate.core.navigation
import com.yandey.kmplate.core.navigation.route.ArticlesRoute
import com.yandey.kmplate.core.navigation.route.BackgroundTasksRoute
import com.yandey.kmplate.core.navigation.route.PrivateNoteRoute
import com.yandey.kmplate.core.navigation.route.PublishersRoute
import com.yandey.kmplate.core.navigation.route.RegistrationRoute
import com.yandey.kmplate.core.navigation.route.RemindersRoute
import com.yandey.kmplate.core.navigation.route.ReportsRoute
import com.yandey.kmplate.core.navigation.route.SettingsRoute
import com.yandey.kmplate.core.navigation.route.WebpagesRoute
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclassesOfSealed

/**
 * Every route the back stack can hold, for Android process death and iOS state restoration (iOS has no reflection, so each
 * route must be registered). One line per feature group; a new route inside an existing group needs nothing here.
 */
@OptIn(ExperimentalSerializationApi::class)
internal val routeSerializersModule = SerializersModule {
    polymorphic(NavRoute::class) {
        subclassesOfSealed<ArticlesRoute>() // sample:articles
        subclassesOfSealed<SettingsRoute>() // sample:settings
        subclassesOfSealed<RegistrationRoute>() // sample:registration
        subclassesOfSealed<BackgroundTasksRoute>() // sample:backgroundtasks
        subclassesOfSealed<PublishersRoute>() // sample:publishers
        subclassesOfSealed<WebpagesRoute>() // sample:webpages
        // shell:articles subclassesOfSealed<ShellRoute>()
        subclassesOfSealed<ReportsRoute>() // sample:reports
        subclassesOfSealed<RemindersRoute>() // sample:reminders
        subclassesOfSealed<PrivateNoteRoute>() // sample:privatenote
    }
}