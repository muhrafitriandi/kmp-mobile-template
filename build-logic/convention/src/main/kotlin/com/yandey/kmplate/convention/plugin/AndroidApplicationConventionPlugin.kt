package com.yandey.kmplate.convention.plugin

import com.android.build.api.dsl.ApkSigningConfig
import com.android.build.api.dsl.ApplicationExtension
import com.yandey.kmplate.convention.android.registerPrintAppVersionTask
import com.yandey.kmplate.convention.android.registerRunTasks
import com.yandey.kmplate.convention.applyPlugins
import com.yandey.kmplate.convention.dependency.registerModuleDependencyCheck
import com.yandey.kmplate.convention.intVersion
import com.yandey.kmplate.convention.library
import com.yandey.kmplate.convention.libs
import com.yandey.kmplate.convention.model.AndroidResources
import com.yandey.kmplate.convention.model.AppBuildType
import com.yandey.kmplate.convention.model.AppEnvironment
import com.yandey.kmplate.convention.model.BaselineProfileConfig
import com.yandey.kmplate.convention.model.CatalogAliases.Libraries
import com.yandey.kmplate.convention.model.AppVersion
import com.yandey.kmplate.convention.model.CatalogAliases.Plugins
import com.yandey.kmplate.convention.model.CatalogAliases.Versions
import com.yandey.kmplate.convention.model.GradleConfigurations
import com.yandey.kmplate.convention.model.ProguardFiles
import com.yandey.kmplate.convention.model.ReleaseSigning
import com.yandey.kmplate.convention.version
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile

/** `:androidApp`: app identity per environment, SDK levels, build types, R8 and release signing. */
class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        applyPlugins(
            Plugins.ANDROID_APPLICATION,
            // Consumes the profile `:baselineprofile` generates (ADR 0006); the build file adds `baselineProfile(projects.baselineprofile)`.
            Plugins.ANDROIDX_BASELINE_PROFILE,
            Plugins.CONVENTION_KTLINT,
            Plugins.CONVENTION_DETEKT,
        )

        registerModuleDependencyCheck()
        registerRunTasks()
        registerPrintAppVersionTask()

        val environment = AppEnvironment.of(this)
        val jvmTarget = libs.version(Versions.JVM_TARGET)

        extensions.configure<ApplicationExtension> {
            namespace = libs.version(Versions.NAMESPACE)
            compileSdk = libs.intVersion(Versions.COMPILE_SDK)
            // Off by default since AGP 9; needed for the per-environment app_name.
            buildFeatures.resValues = true

            defaultConfig {
                applicationId = libs.version(Versions.APPLICATION_ID)
                applicationIdSuffix = environment.applicationIdSuffix
                minSdk = libs.intVersion(Versions.MIN_SDK)
                targetSdk = libs.intVersion(Versions.TARGET_SDK)
                versionName = libs.version(Versions.VERSION_NAME)
                versionCode = AppVersion.code(libs.version(Versions.VERSION_NAME))
                resValue(
                    AndroidResources.TYPE_STRING,
                    AndroidResources.APP_NAME,
                    libs.version(Versions.APP_NAME) + environment.appNameSuffix,
                )
            }

            compileOptions {
                sourceCompatibility = JavaVersion.toVersion(jvmTarget)
                targetCompatibility = JavaVersion.toVersion(jvmTarget)
            }

            packaging.resources.excludes += AndroidResources.PACKAGING_EXCLUDES

            sourceSets.matching { it.name in BaselineProfileConfig.GENERATED_RELEASE_BUILD_TYPES }.configureEach {
                kotlin.directories.add(BaselineProfileConfig.RELEASE_KOTLIN_SOURCES)
            }

            val releaseSigning = releaseSigningConfig(this)
            AppBuildType.all.forEach { type ->
                buildTypes.getByName(type.name) {
                    isMinifyEnabled = type.isMinifyEnabled
                    isShrinkResources = type.isShrinkResources
                    if (type.proguardFiles.isNotEmpty()) {
                        proguardFiles(getDefaultProguardFile(ProguardFiles.ANDROID_OPTIMIZE), *type.proguardFiles.toTypedArray())
                    }
                    if (type == AppBuildType.Release) signingConfig = releaseSigning
                }
            }
        }

        dependencies {
            // Installs the baseline profile on devices where Play doesn't (sideloads, older Play Store).
            add(GradleConfigurations.IMPLEMENTATION, libs.library(Libraries.ANDROIDX_PROFILEINSTALLER))
        }

        tasks.withType<KotlinJvmCompile>().configureEach {
            compilerOptions.jvmTarget.set(JvmTarget.fromTarget(jvmTarget))
        }
    }

    /** Signed only when every signing env var is set. Otherwise the release build stays unsigned (CI release job fails). */
    private fun Project.releaseSigningConfig(android: ApplicationExtension): ApkSigningConfig? {
        fun env(name: String): String? = providers.environmentVariable(name).orNull
        val keystorePath = env(ReleaseSigning.KEYSTORE_PATH) ?: return null
        val keystorePassword = env(ReleaseSigning.KEYSTORE_PASSWORD) ?: return null
        val alias = env(ReleaseSigning.KEY_ALIAS) ?: return null
        val aliasPassword = env(ReleaseSigning.KEY_PASSWORD) ?: return null
        return android.signingConfigs.create(ReleaseSigning.CONFIG_NAME) {
            storeFile = file(keystorePath)
            storePassword = keystorePassword
            keyAlias = alias
            keyPassword = aliasPassword
        }
    }
}