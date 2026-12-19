package com.yandey.kmplate.convention.plugin

import com.yandey.kmplate.convention.androidLibraryTarget
import com.yandey.kmplate.convention.applyPlugins
import com.yandey.kmplate.convention.configureComposeCompilerReports
import com.yandey.kmplate.convention.configureLegacyLocaleResources
import com.yandey.kmplate.convention.kotlinMultiplatform
import com.yandey.kmplate.convention.library
import com.yandey.kmplate.convention.libs
import com.yandey.kmplate.convention.model.CatalogAliases.Libraries
import com.yandey.kmplate.convention.model.CatalogAliases.Plugins
import com.yandey.kmplate.convention.model.ComposeResourcesConfig
import com.yandey.kmplate.convention.model.GradleConfigurations
import com.yandey.kmplate.convention.pathToPackageName
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.jetbrains.compose.ComposeExtension
import org.jetbrains.compose.resources.ResourcesExtension

/**
 * `kmp.library` + the Compose compiler, the Compose runtime and `@Preview` support. Nothing else: a module adds what it uses
 * (`libs.bundles.compose.ui`, `libs.compose.material3`, `libs.compose.components.resources`).
 */
class CmpLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        applyPlugins(
            Plugins.CONVENTION_KMP_LIBRARY,
            Plugins.COMPOSE_MULTIPLATFORM,
            Plugins.COMPOSE_COMPILER,
        )

        configureComposeCompilerReports()

        androidLibraryTarget {
            // Compose resources (strings, drawables) need Android resources; it is a target setting, not a dependency.
            androidResources.enable = true
        }

        extensions.configure<ComposeExtension> {
            // Default is `<rootProject.name>.<module>.generated.resources`, which breaks every import when the template is renamed.
            extensions.configure<ResourcesExtension> {
                packageOfResClass = pathToPackageName() + ComposeResourcesConfig.RES_CLASS_PACKAGE_SUFFIX
            }
        }

        configureLegacyLocaleResources()

        kotlinMultiplatform {
            sourceSets.commonMain.dependencies {
                implementation(libs.library(Libraries.COMPOSE_RUNTIME))
                implementation(libs.library(Libraries.COMPOSE_UI_TOOLING_PREVIEW))
            }
        }

        dependencies {
            // KMP modules have no build types (no debugImplementation): this is how @Preview renders in Android Studio.
            add(GradleConfigurations.ANDROID_RUNTIME_CLASSPATH, libs.library(Libraries.COMPOSE_UI_TOOLING))
        }
    }
}