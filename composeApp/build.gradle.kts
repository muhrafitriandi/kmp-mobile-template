import org.jetbrains.kotlin.gradle.plugin.mpp.Framework
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget

plugins {
    alias(libs.plugins.convention.cmp.application)
    alias(libs.plugins.convention.koin)
    alias(libs.plugins.convention.compose.ui.test)
}

kotlin {
    targets.withType<KotlinNativeTarget>().configureEach {
        // Exported: iosApp gives it the reporter that turns a Kotlin crash into one Crashlytics report.
        binaries.withType<Framework>().configureEach { export(libs.nsexception.kt.core) }
    }
    sourceSets {
        commonMain.dependencies {
            // api: initKoin takes its EnvironmentConfig, which :androidApp passes (ADR 0024).
            api(projects.core.common)
            // Every module that contributes Koin definitions: the graph is checked here, where Koin starts.
            implementation(projects.core.observability)
            implementation(projects.core.network)
            implementation(projects.core.security)
            implementation(projects.core.navigation)
            implementation(projects.core.presentation)
            implementation(projects.core.database)
            implementation(projects.core.datastore)
            implementation(projects.core.platform)
            implementation(projects.feature.articles.domain)
            implementation(projects.feature.articles.data)
            implementation(projects.feature.articles.presentation)
            implementation(projects.feature.settings.domain)
            implementation(projects.feature.settings.data)
            implementation(projects.feature.settings.presentation)
            implementation(projects.feature.registration.domain)
            implementation(projects.feature.registration.data)
            implementation(projects.feature.registration.presentation)
            implementation(projects.feature.backgroundtasks.domain)
            implementation(projects.feature.backgroundtasks.data)
            implementation(projects.feature.backgroundtasks.presentation)
            implementation(projects.feature.publishers.domain)
            implementation(projects.feature.publishers.data)
            implementation(projects.feature.publishers.presentation)
            implementation(projects.feature.webpages.presentation)
            implementation(projects.feature.reminders.presentation)
            implementation(projects.feature.privatenote.presentation)
            implementation(projects.feature.reports.domain)
            implementation(projects.feature.reports.data)
            implementation(projects.feature.reports.presentation)

            implementation(projects.core.designsystem)
            implementation(projects.core.notification)
            implementation(projects.core.unlock)
            implementation(projects.core.webview)
            implementation(projects.core.background)
            implementation(libs.bundles.compose.ui)
            implementation(libs.compose.material3)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.compose.components.resources)
            // The one image setup of the app (ADR 0037); core:presentation draws the images.
            implementation(libs.coil.compose)
            implementation(libs.coil.network.ktor3)
        }
        androidMain.dependencies {
            // LocalActivity: the system bars follow the app's theme (SystemBarsFollowTheme).
            implementation(libs.androidx.activity.compose)
        }
        iosMain.dependencies {
            api(libs.nsexception.kt.core)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
            implementation(projects.feature.articles.testing)
            implementation(projects.feature.registration.testing)
        }
        getByName("androidDeviceTest").dependencies {
            implementation(libs.koin.android)
            // Names what holds a leaked activity, when the leak test fails (ADR 0036).
            implementation(libs.leakcanary.shark.android)
        }
    }
}