package com.yandey.kmplate.convention

import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import com.yandey.kmplate.convention.model.AndroidTesting
import com.yandey.kmplate.convention.model.CatalogAliases.Libraries
import com.yandey.kmplate.convention.model.CatalogAliases.Versions
import org.gradle.api.Project
import org.gradle.api.plugins.ExtensionAware
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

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
    }

    kotlinMultiplatform {
        iosArm64()
        iosSimulatorArm64()

        sourceSets.commonTest.dependencies {
            implementation(libs.library(Libraries.KOTLIN_TEST))
            implementation(libs.library(Libraries.KOTEST_ASSERTIONS_CORE))
        }
    }

    tasks.withType<Test>().configureEach {
        filter {
            AndroidTesting.HOST_EXCLUDED_TEST_PATTERNS.forEach(::excludeTestsMatching)
            isFailOnNoMatchingTests = false
        }
    }
}