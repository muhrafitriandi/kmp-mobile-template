package com.yandey.kmplate.convention.plugin

import androidx.baselineprofile.gradle.consumer.BaselineProfileConsumerExtension
import com.android.build.api.dsl.ApkSigningConfig
import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import com.android.build.api.variant.HostTestBuilder
import com.yandey.kmplate.convention.android.checkReadableClassesOf
import com.yandey.kmplate.convention.android.configureCrashReporting
import com.yandey.kmplate.convention.android.refuseDebugKeyFor
import com.yandey.kmplate.convention.android.registerPrintAppVersionTask
import com.yandey.kmplate.convention.applyPlugins
import com.yandey.kmplate.convention.dependency.registerModuleDependencyCheck
import com.yandey.kmplate.convention.env.GenerateEnvironmentValuesTask
import com.yandey.kmplate.convention.env.buildOnlyEnvFileValues
import com.yandey.kmplate.convention.env.registerEnvironmentValues
import com.yandey.kmplate.convention.intVersion
import com.yandey.kmplate.convention.library
import com.yandey.kmplate.convention.libs
import com.yandey.kmplate.convention.model.AndroidResources
import com.yandey.kmplate.convention.model.AppBuildType
import com.yandey.kmplate.convention.model.AppEnvironment
import com.yandey.kmplate.convention.model.AppVersion
import com.yandey.kmplate.convention.model.BaselineProfileConfig
import com.yandey.kmplate.convention.model.CatalogAliases.Libraries
import com.yandey.kmplate.convention.model.CatalogAliases.Plugins
import com.yandey.kmplate.convention.model.CatalogAliases.Versions
import com.yandey.kmplate.convention.model.EnvironmentCode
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

/**
 * `:androidApp`: one product flavor per environment (ADR 0024) with its app identity and its env values, SDK levels,
 * build types, R8 and release signing.
 */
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
        registerPrintAppVersionTask()

        val jvmTarget = libs.version(Versions.JVM_TARGET)
        val releaseKey = resolveReleaseKey()

        extensions.configure<ApplicationExtension> {
            namespace = libs.version(Versions.NAMESPACE)
            compileSdk = libs.intVersion(Versions.COMPILE_SDK)
            // Off by default since AGP 9; needed for the per-environment app_name.
            buildFeatures.resValues = true

            defaultConfig {
                applicationId = libs.version(Versions.APPLICATION_ID)
                minSdk = libs.intVersion(Versions.MIN_SDK)
                targetSdk = libs.intVersion(Versions.TARGET_SDK)
                versionName = libs.version(Versions.VERSION_NAME)
                versionCode = AppVersion.code(libs.version(Versions.VERSION_NAME))
            }

            // devDebug, qaDebug, prodRelease, …: Android Studio's Build Variants and Run button pick the environment.
            flavorDimensions += AppEnvironment.FLAVOR_DIMENSION
            AppEnvironment.entries.forEach { environment ->
                productFlavors.create(environment.key) {
                    dimension = AppEnvironment.FLAVOR_DIMENSION
                    isDefault = environment == AppEnvironment.DEFAULT
                    applicationIdSuffix = environment.applicationIdSuffix
                    resValue(AndroidResources.TYPE_STRING, AndroidResources.APP_NAME, libs.version(Versions.APP_NAME) + environment.appNameSuffix)
                }
            }

            compileOptions {
                sourceCompatibility = JavaVersion.toVersion(jvmTarget)
                targetCompatibility = JavaVersion.toVersion(jvmTarget)
            }

            packaging.resources.excludes += AndroidResources.PACKAGING_EXCLUDES

            sourceSets.matching { it.name in BaselineProfileConfig.GENERATED_RELEASE_BUILD_TYPES }.configureEach {
                kotlin.directories.add(BaselineProfileConfig.RELEASE_KOTLIN_SOURCES)
            }

            val releaseSigning = releaseSigningConfig(this, releaseKey)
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

        configureCrashReporting()

        // One profile for every environment: the code paths are the same, so it lives in src/main and not per flavor.
        extensions.configure<BaselineProfileConsumerExtension> {
            mergeIntoMain = true
        }

        // Each variant compiles its flavor's values as `buildEnvironment`, which `KmplateApplication` starts Koin with.
        extensions.configure<ApplicationAndroidComponentsExtension> {
            // Host tests once, on dev: the shell has the same code in every flavor, and CI holds only dev's values.
            beforeVariants { variant ->
                if (variant.flavorName != AppEnvironment.DEFAULT.key) variant.hostTests[HostTestBuilder.UNIT_TEST_TYPE]?.enable = false
            }
            onVariants { variant ->
                val environment = AppEnvironment.ofFlavor(variant.flavorName)
                val shipsWithDebugKey = variant.buildType == AppBuildType.Release.name && releaseKey == ReleaseSigning.Key.Debug
                if (environment.releaseNeedsUploadKey && shipsWithDebugKey) refuseDebugKeyFor(variant.name)
                if (variant.buildType == AppBuildType.Release.name) checkReadableClassesOf(variant, libs.version(Versions.NAMESPACE))
                val generate = registerEnvironmentValues(variant.name, environment, EnvironmentCode.APP_VALUES_PROPERTY, EnvironmentCode.APP_VALUES_FILE)
                variant.sources.kotlin?.addGeneratedSourceDirectory(generate, GenerateEnvironmentValuesTask::outputDirectory)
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

    /** The upload key from environment variables, else from `env.properties`, or the debug key ([ReleaseSigning.key]). */
    private fun Project.resolveReleaseKey(): ReleaseSigning.Key {
        val fileValues = buildOnlyEnvFileValues()
        return ReleaseSigning.key { name -> providers.environmentVariable(name).orNull ?: fileValues[name] }
    }

    /** A relative keystore path is resolved from the project root, where `env.properties` is. */
    private fun Project.releaseSigningConfig(android: ApplicationExtension, key: ReleaseSigning.Key): ApkSigningConfig = when (key) {
        ReleaseSigning.Key.Debug -> android.signingConfigs.getByName(ReleaseSigning.DEBUG_CONFIG_NAME)
        is ReleaseSigning.Key.Upload -> android.signingConfigs.create(ReleaseSigning.CONFIG_NAME) {
            storeFile = rootProject.file(key.keystorePath)
            storePassword = key.keystorePassword
            keyAlias = key.alias
            keyPassword = key.aliasPassword
        }
    }
}