package com.yandey.kmplate.convention.plugin

import com.yandey.kmplate.convention.applyPlugins
import com.yandey.kmplate.convention.kotlinMultiplatform
import com.yandey.kmplate.convention.library
import com.yandey.kmplate.convention.libs
import com.yandey.kmplate.convention.model.AndroidTesting
import com.yandey.kmplate.convention.model.CatalogAliases.Libraries
import com.yandey.kmplate.convention.model.CatalogAliases.Plugins
import org.gradle.api.Plugin
import org.gradle.api.Project

/**
 * Opt-in: `runComposeUiTest` in `commonTest`, run on a device (`connectedAndroidDeviceTest`) and the iOS simulator.
 * Applies `android.device.test`; `*UiTest` classes are skipped by the host test run. Apply after `cmp.library` / `cmp.application`.
 */
class ComposeUiTestConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        applyPlugins(Plugins.CONVENTION_ANDROID_DEVICE_TEST)

        kotlinMultiplatform {
            sourceSets.commonTest.dependencies {
                implementation(libs.library(Libraries.COMPOSE_UI_TEST))
            }
            sourceSets.getByName(AndroidTesting.DEVICE_TEST_SOURCE_SET).dependencies {
                implementation(libs.library(Libraries.ANDROIDX_COMPOSE_UI_TEST_JUNIT4))
                // Declares the ComponentActivity that runComposeUiTest launches on Android.
                implementation(libs.library(Libraries.ANDROIDX_COMPOSE_UI_TEST_MANIFEST))
                // ui-test-junit4 brings Espresso 3.5, which crashes on API 36 (InputManager.getInstance is gone).
                implementation(libs.library(Libraries.ANDROIDX_TEST_ESPRESSO_CORE))
            }
        }
    }
}