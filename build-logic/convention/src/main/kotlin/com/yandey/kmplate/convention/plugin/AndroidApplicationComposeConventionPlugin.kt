package com.yandey.kmplate.convention.plugin

import com.android.build.api.dsl.ApplicationExtension
import com.yandey.kmplate.convention.applyPlugins
import com.yandey.kmplate.convention.configureComposeCompilerReports
import com.yandey.kmplate.convention.library
import com.yandey.kmplate.convention.libs
import com.yandey.kmplate.convention.model.CatalogAliases.Libraries
import com.yandey.kmplate.convention.model.CatalogAliases.Plugins
import com.yandey.kmplate.convention.model.GradleConfigurations
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/** `android.application` + Compose. `:androidApp` is a normal Android module, so previews use `debugImplementation`. */
class AndroidApplicationComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        applyPlugins(
            Plugins.CONVENTION_ANDROID_APPLICATION,
            Plugins.COMPOSE_COMPILER,
        )

        configureComposeCompilerReports()

        extensions.configure<ApplicationExtension> {
            buildFeatures.compose = true
        }

        dependencies {
            // setContent {} for the Activity that hosts the shared UI.
            add(GradleConfigurations.IMPLEMENTATION, libs.library(Libraries.ANDROIDX_ACTIVITY_COMPOSE))
            add(GradleConfigurations.IMPLEMENTATION, libs.library(Libraries.COMPOSE_UI_TOOLING_PREVIEW))
            add(GradleConfigurations.DEBUG_IMPLEMENTATION, libs.library(Libraries.COMPOSE_UI_TOOLING))
        }
    }
}