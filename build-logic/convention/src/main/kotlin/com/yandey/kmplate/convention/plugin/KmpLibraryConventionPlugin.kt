package com.yandey.kmplate.convention.plugin

import com.yandey.kmplate.convention.applyPlugins
import com.yandey.kmplate.convention.configureCoverage
import com.yandey.kmplate.convention.configureDokka
import com.yandey.kmplate.convention.configureKotlinMultiplatform
import com.yandey.kmplate.convention.dependency.registerModuleDependencyCheck
import com.yandey.kmplate.convention.model.CatalogAliases.Plugins
import org.gradle.api.Plugin
import org.gradle.api.Project

/**
 * Base of every KMP module: Android + iOS targets, host tests, kotlin.test + Kotest, ktlint, Detekt, Kover, Dokka and the module
 * dependency check. Capabilities are separate opt-in plugins.
 */
class KmpLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        applyPlugins(
            Plugins.KOTLIN_MULTIPLATFORM,
            Plugins.ANDROID_KMP_LIBRARY,
            Plugins.CONVENTION_KTLINT,
            Plugins.CONVENTION_DETEKT,
            Plugins.KOVER,
        )
        configureKotlinMultiplatform()
        configureCoverage()
        configureDokka()
        registerModuleDependencyCheck()
    }
}