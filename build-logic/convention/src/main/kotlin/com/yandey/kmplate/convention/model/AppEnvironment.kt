package com.yandey.kmplate.convention.model

import org.gradle.api.GradleException
import org.gradle.api.Project

/**
 * The build environments, defined only here (ADR 0024), so the platforms can't drift apart:
 * - Android: one product flavor each in `:androidApp` ([key] is the flavor name), with its app identity and its values.
 * - iOS: the Xcode configurations (`iosApp/Configuration/<xcodeName>.xcconfig`, generated) pass [key] to Gradle as
 *   [GRADLE_PROPERTY], which picks the values of the framework and, with the default [DEFAULT], of the app tests.
 *
 * [releaseNeedsUploadKey]: this environment's release build is what ships, so it is never signed with the debug key
 * ([ReleaseSigning]); the others fall back to it, so they run from Android Studio without the upload key.
 */
enum class AppEnvironment(
    val key: String,
    val xcodeName: String,
    val applicationIdSuffix: String?,
    val appNameSuffix: String,
    val releaseNeedsUploadKey: Boolean,
) {
    DEV(key = "dev", xcodeName = "Dev", applicationIdSuffix = ".dev", appNameSuffix = " Dev", releaseNeedsUploadKey = false),
    QA(key = "qa", xcodeName = "QA", applicationIdSuffix = ".qa", appNameSuffix = " QA", releaseNeedsUploadKey = false),
    PROD(key = "prod", xcodeName = "Prod", applicationIdSuffix = null, appNameSuffix = "", releaseNeedsUploadKey = true),
    ;

    /** Prefix of this environment's keys in env vars and `env.properties`, e.g. `DEV_`. */
    val keyPrefix: String get() = "${key.uppercase()}$KEY_SEPARATOR"

    companion object {
        /** The environment of an iOS build, the app tests and the env-key checks. Android builds use their flavor. */
        const val GRADLE_PROPERTY = "app.environment"

        /** `:androidApp`'s flavor dimension: one flavor per environment. */
        const val FLAVOR_DIMENSION = "environment"
        private const val KEY_SEPARATOR = "_"
        val DEFAULT = DEV

        fun of(project: Project): AppEnvironment = parse(project.providers.gradleProperty(GRADLE_PROPERTY).orNull)

        /** The environment of an Android variant, by its flavor. */
        fun ofFlavor(flavorName: String?): AppEnvironment = entries.first { it.key == flavorName }

        /** `null` (property not set) is the default; anything else must be an exact key, or the build stops. */
        fun parse(value: String?): AppEnvironment {
            if (value == null) return DEFAULT
            return entries.firstOrNull { it.key == value } ?: throw GradleException(
                "Unknown environment $GRADLE_PROPERTY='$value'. Use one of: ${entries.joinToString { it.key }} (lowercase).\n" +
                    "Set it in gradle.properties (default), with -P$GRADLE_PROPERTY=<env> (terminal, CI), " +
                    "or through the Xcode configuration (iosApp/Configuration/<Env>.xcconfig). Android builds pick a flavor instead.",
            )
        }
    }
}