package com.yandey.kmplate.convention.android

import com.android.build.api.dsl.ApplicationExtension
import com.google.firebase.crashlytics.buildtools.gradle.CrashlyticsExtension
import com.google.gms.googleservices.GoogleServicesPlugin.GoogleServicesPluginConfig
import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import com.yandey.kmplate.convention.applyPlugins
import com.yandey.kmplate.convention.model.AppEnvironment
import com.yandey.kmplate.convention.model.CatalogAliases.Plugins
import org.gradle.api.Project
import org.gradle.api.plugins.ExtensionAware
import org.gradle.kotlin.dsl.configure

private const val GOOGLE_SERVICES_FILE = "google-services.json"

/**
 * Firebase's Gradle plugins, only when an environment has its file from the Firebase console
 * (`androidApp/src/<environment>/google-services.json`). Without any file nothing is applied, so the app builds without a
 * Firebase project, and Crashlytics never starts.
 */
internal fun Project.configureCrashReporting() {
    val configured = AppEnvironment.entries.filter { file("src/${it.key}/$GOOGLE_SERVICES_FILE").exists() }
    if (configured.isEmpty()) return
    applyPlugins(Plugins.GOOGLE_SERVICES, Plugins.FIREBASE_CRASHLYTICS)
    extensions.configure<GoogleServicesPluginConfig> {
        missingGoogleServicesStrategy = MissingGoogleServicesStrategy.IGNORE
    }
    extensions.configure<ApplicationExtension> {
        AppEnvironment.entries.forEach { environment ->
            (productFlavors.getByName(environment.key) as ExtensionAware).extensions.configure<CrashlyticsExtension> {
                mappingFileUploadEnabled = environment in configured
            }
        }
    }
}