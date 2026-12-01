package com.yandey.kmplate.convention.plugin

import com.yandey.kmplate.convention.applyPlugins
import com.yandey.kmplate.convention.kotlinMultiplatform
import com.yandey.kmplate.convention.library
import com.yandey.kmplate.convention.libs
import com.yandey.kmplate.convention.model.CatalogAliases.Libraries
import com.yandey.kmplate.convention.model.CatalogAliases.Plugins
import org.gradle.api.Plugin
import org.gradle.api.Project

/** Koin annotations checked at build time by the Koin Compiler Plugin. Apply after `kmp.library` / `cmp.library`. */
class KoinConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        applyPlugins(Plugins.KOIN_COMPILER)

        kotlinMultiplatform {
            sourceSets.commonMain.dependencies {
                implementation(libs.library(Libraries.KOIN_CORE))
                implementation(libs.library(Libraries.KOIN_ANNOTATIONS))
            }
        }
    }
}