package com.yandey.kmplate.convention.plugin

import com.yandey.kmplate.convention.applyPlugins
import com.yandey.kmplate.convention.kotlinMultiplatform
import com.yandey.kmplate.convention.library
import com.yandey.kmplate.convention.libs
import com.yandey.kmplate.convention.model.CatalogAliases.Libraries
import com.yandey.kmplate.convention.model.CatalogAliases.Plugins
import com.yandey.kmplate.convention.model.GradleConfigurations
import com.yandey.kmplate.convention.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project

/**
 * Koin annotations checked at build time by the Koin Compiler Plugin. Apply after `kmp.library` / `cmp.library`, or in
 * `:androidApp` for the Android-shell bindings of ADR 0006 (debug tooling).
 */
class KoinConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        applyPlugins(Plugins.KOIN_COMPILER)

        val koin = listOf(Libraries.KOIN_CORE, Libraries.KOIN_ANNOTATIONS).map { libs.library(it) }
        pluginManager.withPlugin(libs.pluginId(Plugins.KOTLIN_MULTIPLATFORM)) {
            kotlinMultiplatform {
                sourceSets.commonMain.dependencies { koin.forEach { implementation(it) } }
            }
        }
        pluginManager.withPlugin(libs.pluginId(Plugins.ANDROID_APPLICATION)) {
            koin.forEach { dependencies.add(GradleConfigurations.IMPLEMENTATION, it) }
        }
    }
}