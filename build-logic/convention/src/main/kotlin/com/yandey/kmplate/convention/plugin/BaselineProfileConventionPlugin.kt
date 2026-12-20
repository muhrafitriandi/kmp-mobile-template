package com.yandey.kmplate.convention.plugin

import androidx.baselineprofile.gradle.producer.BaselineProfileProducerExtension
import com.android.build.api.dsl.TestExtension
import com.android.build.api.variant.TestAndroidComponentsExtension
import com.yandey.kmplate.convention.applyPlugins
import com.yandey.kmplate.convention.dependency.registerModuleDependencyCheck
import com.yandey.kmplate.convention.intVersion
import com.yandey.kmplate.convention.library
import com.yandey.kmplate.convention.libs
import com.yandey.kmplate.convention.model.AndroidTesting
import com.yandey.kmplate.convention.model.AppEnvironment
import com.yandey.kmplate.convention.model.BaselineProfileConfig
import com.yandey.kmplate.convention.model.CatalogAliases.Libraries
import com.yandey.kmplate.convention.model.CatalogAliases.Plugins
import com.yandey.kmplate.convention.model.CatalogAliases.Versions
import com.yandey.kmplate.convention.model.GradleConfigurations
import com.yandey.kmplate.convention.model.ModulePaths
import com.yandey.kmplate.convention.version
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile

/**
 * `:baselineprofile` (ADR 0006): a `com.android.test` module whose Macrobenchmark journeys generate `:androidApp`'s
 * baseline profile (`./gradlew :androidApp:generateBaselineProfile`) and measure start-up. Runs on a connected device or
 * emulator; `.github/workflows/baseline-profile.yml` does both on CI.
 */
class BaselineProfileConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        applyPlugins(
            Plugins.ANDROID_TEST,
            Plugins.ANDROIDX_BASELINE_PROFILE,
            Plugins.CONVENTION_KTLINT,
            Plugins.CONVENTION_DETEKT,
        )

        // No project dependencies allowed, but the module graph reads every module's edges file.
        registerModuleDependencyCheck()

        val jvmTarget = libs.version(Versions.JVM_TARGET)

        extensions.configure<TestExtension> {
            namespace = libs.version(Versions.NAMESPACE) + BaselineProfileConfig.NAMESPACE_SUFFIX
            compileSdk = libs.intVersion(Versions.COMPILE_SDK)
            targetProjectPath = ModulePaths.SEPARATOR + ModulePaths.ANDROID_APP

            defaultConfig {
                minSdk = libs.intVersion(Versions.BASELINE_PROFILE_MIN_SDK)
                targetSdk = libs.intVersion(Versions.TARGET_SDK)
                testInstrumentationRunner = AndroidTesting.INSTRUMENTATION_RUNNER
            }

            // The journeys run against the dev APK: one profile serves every environment, and CI has dev's values.
            defaultConfig.missingDimensionStrategy(AppEnvironment.FLAVOR_DIMENSION, AppEnvironment.DEFAULT.key)

            compileOptions {
                sourceCompatibility = JavaVersion.toVersion(jvmTarget)
                targetCompatibility = JavaVersion.toVersion(jvmTarget)
            }
        }

        extensions.configure<BaselineProfileProducerExtension> {
            // The device or emulator that is plugged in, not a Gradle managed device: CI starts its own emulator.
            useConnectedDevices = true
        }

        // The journeys need the id of the APK under test, which differs per environment (`.dev`, `.qa`); the plugin doesn't pass it.
        extensions.configure<TestAndroidComponentsExtension> {
            onVariants { variant ->
                val apks = variant.artifacts.getBuiltArtifactsLoader()
                variant.instrumentationRunnerArguments.put(
                    BaselineProfileConfig.TARGET_APP_ID_ARGUMENT,
                    variant.testedApks.map { apks.load(it)?.applicationId.orEmpty() },
                )
            }
        }

        tasks.withType<KotlinJvmCompile>().configureEach {
            compilerOptions.jvmTarget.set(JvmTarget.fromTarget(jvmTarget))
        }

        dependencies {
            add(GradleConfigurations.IMPLEMENTATION, libs.library(Libraries.ANDROIDX_TEST_EXT_JUNIT))
            add(GradleConfigurations.IMPLEMENTATION, libs.library(Libraries.ANDROIDX_TEST_UIAUTOMATOR))
            add(GradleConfigurations.IMPLEMENTATION, libs.library(Libraries.ANDROIDX_BENCHMARK_MACRO_JUNIT4))
        }
    }
}