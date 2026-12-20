package com.yandey.kmplate.convention.plugin

import com.yandey.kmplate.convention.applyPlugins
import com.yandey.kmplate.convention.env.registerSharedEnvironmentValues
import com.yandey.kmplate.convention.ios.registerIosEnvironmentConfigTasks
import com.yandey.kmplate.convention.kotlinMultiplatform
import com.yandey.kmplate.convention.model.CatalogAliases.Plugins
import com.yandey.kmplate.convention.pathToFrameworkName
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget

/**
 * `:composeApp`: `cmp.library` + the static iOS framework that `iosApp` links (`:composeApp` → `ComposeApp`), and the
 * per-environment xcconfig files of `iosApp` (generated from AppEnvironment, drift-checked in `check`), and the
 * environment values iOS and the app tests start Koin with (ADR 0024).
 */
class CmpApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        applyPlugins(Plugins.CONVENTION_CMP_LIBRARY)

        val frameworkName = pathToFrameworkName()
        kotlinMultiplatform {
            targets.withType(KotlinNativeTarget::class.java).configureEach {
                binaries.framework {
                    baseName = frameworkName
                    isStatic = true
                }
            }
        }

        registerIosEnvironmentConfigTasks()
        registerSharedEnvironmentValues()
    }
}