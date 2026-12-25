plugins {
    alias(libs.plugins.convention.coverage)
}

dependencies {
    // Every shipped KMP module (each applies Kover through kmp.library). Add new modules here. Test-support modules
    // (core:testing, feature:*:testing) stay out: they aren't shipped code.
    kover(projects.composeApp)
    kover(projects.core.common)
    kover(projects.core.presentation)
    kover(projects.core.navigation)
    kover(projects.core.observability)
    kover(projects.core.network)
    kover(projects.core.database)
    kover(projects.core.datastore)
    kover(projects.core.security)
    kover(projects.core.designsystem)
    kover(projects.core.background)
    kover(projects.core.platform)
    kover(projects.core.webview)
    kover(projects.feature.articles.domain)
    kover(projects.feature.articles.data)
    kover(projects.feature.articles.presentation)
    kover(projects.feature.settings.domain)
    kover(projects.feature.settings.data)
    kover(projects.feature.settings.presentation)
    kover(projects.feature.registration.domain)
    kover(projects.feature.registration.data)
    kover(projects.feature.registration.presentation)
    kover(projects.feature.backgroundtasks.domain)
    kover(projects.feature.backgroundtasks.data)
    kover(projects.feature.backgroundtasks.presentation)
    kover(projects.feature.publishers.domain)
    kover(projects.feature.publishers.data)
    kover(projects.feature.publishers.presentation)
    kover(projects.feature.webpages.presentation)
}