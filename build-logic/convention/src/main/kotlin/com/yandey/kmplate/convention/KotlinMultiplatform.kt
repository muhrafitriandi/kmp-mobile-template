package com.yandey.kmplate.convention

import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import com.yandey.kmplate.convention.model.AndroidTesting
import com.yandey.kmplate.convention.model.CatalogAliases.Libraries
import com.yandey.kmplate.convention.model.CatalogAliases.Versions
import com.yandey.kmplate.convention.model.IosTesting
import com.yandey.kmplate.convention.model.ProguardFiles
import org.gradle.api.Project
import org.gradle.api.plugins.ExtensionAware
import org.gradle.api.services.BuildService
import org.gradle.api.services.BuildServiceParameters
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.exclude
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.mpp.TestExecutable
import org.jetbrains.kotlin.gradle.targets.native.tasks.KotlinNativeSimulatorTest

internal fun Project.kotlinMultiplatform(action: KotlinMultiplatformExtension.() -> Unit) = extensions.configure<KotlinMultiplatformExtension>(action)

/** The AGP KMP android target (`kotlin { android { } }`). */
internal fun Project.androidLibraryTarget(action: KotlinMultiplatformAndroidLibraryTarget.() -> Unit) =
    kotlinMultiplatform { (this as ExtensionAware).extensions.configure<KotlinMultiplatformAndroidLibraryTarget>(action) }

/** What every KMP module needs: Android + iOS targets, Android host tests (JVM unit tests), kotlin.test and Kotest assertions. Nothing else. */
internal fun Project.configureKotlinMultiplatform() {
    androidLibraryTarget {
        namespace = pathToPackageName()
        compileSdk = libs.intVersion(Versions.COMPILE_SDK)
        minSdk = libs.intVersion(Versions.MIN_SDK)
        compilerOptions.jvmTarget.set(JvmTarget.fromTarget(libs.version(Versions.JVM_TARGET)))
        withHostTest { }
        val rules = layout.projectDirectory.file(ProguardFiles.MODULE_RULES).asFile
        if (rules.exists()) {
            optimization.consumerKeepRules.apply {
                publish = true
                file(rules)
            }
        }
    }

    kotlinMultiplatform {
        iosArm64()
        iosSimulatorArm64 {
            // A simulator binary carries its entitlements in a __TEXT,__entitlements section (what Xcode does): without
            // keychain-access-groups, Keychain calls fail with errSecMissingEntitlement (-34018).
            val entitlements = layout.projectDirectory.file(IosTesting.TEST_ENTITLEMENTS).asFile
            if (entitlements.exists()) {
                binaries.withType<TestExecutable>().configureEach {
                    linkerOpts("-sectcreate", "__TEXT", "__entitlements", entitlements.absolutePath)
                }
            }
        }

        sourceSets.commonTest.dependencies {
            implementation(libs.library(Libraries.KOTLIN_TEST))
            implementation(libs.library(Libraries.KOTEST_ASSERTIONS_CORE))
            // Property-based tests with random input (ADR 0028, kmp-unit-testing). Its engine brings the coroutines debug
            // agent, which only runs on a desktop JVM; its JNA jars break the packaging of an Android device-test APK.
            implementation(libs.library(Libraries.KOTEST_PROPERTY).get().copy()) {
                exclude(group = AndroidTesting.COROUTINES_DEBUG_GROUP, module = AndroidTesting.COROUTINES_DEBUG_MODULE)
            }
        }
    }

    configureTestRetryOnCi()

    tasks.withType<Test>().configureEach {
        filter {
            AndroidTesting.HOST_EXCLUDED_TEST_PATTERNS.forEach(::excludeTestsMatching)
            isFailOnNoMatchingTests = false
        }
    }

    // Standalone simulators (the default) have no Keychain (errSecNotAvailable): with -Pios.simulator.device=<name or UDID>,
    // simulator tests run on that already booted device instead, like an app would (ios.yml boots one).
    // One device runs one test binary at a time: with org.gradle.parallel, several modules' UI tests on the same simulator
    // starve each other and time out with UncompletedCoroutinesError. Compiling and linking stay parallel.
    providers.gradleProperty(IosTesting.SIMULATOR_DEVICE_PROPERTY).orNull?.let { device ->
        val simulator = gradle.sharedServices.registerIfAbsent(IosTesting.SHARED_SIMULATOR_SERVICE, SharedSimulator::class.java) {
            maxParallelUsages.set(1)
        }
        tasks.withType<KotlinNativeSimulatorTest>().configureEach {
            this.device.set(device)
            standalone.set(false)
            usesService(simulator)
        }
    }
}

/** A lock for the one booted simulator that every module's iOS tests share (`-Pios.simulator.device`). */
abstract class SharedSimulator : BuildService<BuildServiceParameters.None>