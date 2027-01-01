package com.yandey.kmplate.core.testing.navigation
import com.yandey.kmplate.core.navigation.NavRoute
import com.yandey.kmplate.core.navigation.route.ArticlesRoute
import com.yandey.kmplate.core.navigation.route.BackgroundTasksRoute
import com.yandey.kmplate.core.navigation.route.PrivateNoteRoute
import com.yandey.kmplate.core.navigation.route.PublishersRoute
import com.yandey.kmplate.core.navigation.route.RegistrationRoute
import com.yandey.kmplate.core.navigation.route.RemindersRoute
import com.yandey.kmplate.core.navigation.route.ReportsRoute
import com.yandey.kmplate.core.navigation.route.SettingsRoute
import com.yandey.kmplate.core.navigation.route.WebpagesRoute

/**
 * Every screen of the app, one route each, for the tests that go through all of them. The generators add a new screen;
 * `ModuleBoundariesTest` fails when one is missing.
 */
val appRoutes: List<NavRoute> = listOf(
    ReportsRoute.Topic, // sample:reports
    ReportsRoute.Details, // sample:reports
    ReportsRoute.Review, // sample:reports
    RemindersRoute.Home, // sample:reminders
    PrivateNoteRoute.Home, // sample:privatenote
    PublishersRoute.Home, // sample:publishers
    WebpagesRoute.Home, // sample:webpages
    WebpagesRoute.Site, // sample:webpages
    WebpagesRoute.Feedback, // sample:webpages
    BackgroundTasksRoute.Home, // sample:backgroundtasks
    SettingsRoute.Home, // sample:settings
    ArticlesRoute.List, // sample:articles
    ArticlesRoute.OnlineList, // sample:articles
    ArticlesRoute.Detail(articleId = 41_033), // sample:articles
    RegistrationRoute.CreateProfile, // sample:registration
    RegistrationRoute.PickCountry(selected = "ID"), // sample:registration
    // shell:articles ShellRoute.Home,
)