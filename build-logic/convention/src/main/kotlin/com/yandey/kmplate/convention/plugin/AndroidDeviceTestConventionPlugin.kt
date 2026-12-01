package com.yandey.kmplate.convention.plugin

import com.yandey.kmplate.convention.androidLibraryTarget
import com.yandey.kmplate.convention.kotlinMultiplatform
import com.yandey.kmplate.convention.library
import com.yandey.kmplate.convention.libs
import com.yandey.kmplate.convention.model.AndroidTesting
import com.yandey.kmplate.convention.model.CatalogAliases.Libraries
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.plugin.KotlinSourceSetTree

/**
 * Opt-in: Android device tests (`androidDeviceTest`, `connectedAndroidDeviceTest`) for modules with integration or UI tests.
 * `commonTest` is compiled into them too. Apply after `kmp.library` / `cmp.library`.
 */
class AndroidDeviceTestConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        androidLibraryTarget {
            withDeviceTestBuilder { sourceSetTreeName = KotlinSourceSetTree.test.name }.configure {
                instrumentationRunner = AndroidTesting.INSTRUMENTATION_RUNNER
            }
        }

        kotlinMultiplatform {
            sourceSets.getByName(AndroidTesting.DEVICE_TEST_SOURCE_SET).dependencies {
                implementation(libs.library(Libraries.ANDROIDX_TEST_RUNNER))
            }
        }
    }
}