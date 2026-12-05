package com.yandey.kmplate.convention.plugin

import com.yandey.kmplate.convention.applyPlugins
import com.yandey.kmplate.convention.bundle
import com.yandey.kmplate.convention.kotlinMultiplatform
import com.yandey.kmplate.convention.library
import com.yandey.kmplate.convention.libs
import com.yandey.kmplate.convention.model.CatalogAliases.Bundles
import com.yandey.kmplate.convention.model.CatalogAliases.Libraries
import com.yandey.kmplate.convention.model.CatalogAliases.Plugins
import com.yandey.kmplate.convention.model.ProjectPaths
import org.gradle.api.Plugin
import org.gradle.api.Project

/** Feature presentation modules: `cmp.library` + `koin` + `compose.ui.test`, ViewModel, Navigation 3 and the shared UI core modules. */
class CmpFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        applyPlugins(
            Plugins.CONVENTION_CMP_LIBRARY,
            Plugins.CONVENTION_KOIN,
            // Every feature screen gets UI tests (kmp-project-conventions, testing per layer).
            Plugins.CONVENTION_COMPOSE_UI_TEST,
        )

        kotlinMultiplatform {
            sourceSets.commonMain.dependencies {
                implementation(project(ProjectPaths.CORE_PRESENTATION))
                implementation(project(ProjectPaths.CORE_DESIGNSYSTEM))
                implementation(project(ProjectPaths.CORE_NAVIGATION))

                implementation(libs.bundle(Bundles.COMPOSE_UI))

                implementation(libs.library(Libraries.KOIN_COMPOSE_VIEWMODEL))
                implementation(libs.library(Libraries.LIFECYCLE_VIEWMODEL_COMPOSE))
                implementation(libs.library(Libraries.LIFECYCLE_RUNTIME_COMPOSE))
                implementation(libs.library(Libraries.LIFECYCLE_VIEWMODEL_SAVEDSTATE))
                implementation(libs.library(Libraries.NAVIGATION3_UI))
            }
        }
    }
}