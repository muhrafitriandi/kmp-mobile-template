package com.yandey.kmplate.feature.reports.presentation.navigation

import androidx.navigation3.runtime.EntryProviderScope
import com.yandey.kmplate.core.navigation.NavRoute
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.navigation.route.ReportsRoute
import com.yandey.kmplate.feature.reports.presentation.details.ReportDetailsEntry
import com.yandey.kmplate.feature.reports.presentation.review.ReportReviewEntry
import com.yandey.kmplate.feature.reports.presentation.topic.ReportTopicEntry

/** The feature's screens; `App()` calls this once inside its `NavigationHost`. */
fun EntryProviderScope<NavRoute>.reportsEntries(navigator: Navigator) {
    entry<ReportsRoute.Topic> { ReportTopicEntry(navigator) }
    entry<ReportsRoute.Details> { ReportDetailsEntry(navigator) }
    entry<ReportsRoute.Review> { ReportReviewEntry(navigator) }
}