package com.yandey.kmplate.convention.model

import org.gradle.api.GradleException
import org.gradle.api.Project

/**
 * The build environments, defined only here. One Gradle property ([GRADLE_PROPERTY]) selects the environment for
 * BuildKonfig (every module), the Android app identity and, through the generated `iosApp/Configuration/<xcodeName>.xcconfig`,
 * the iOS app identity, so none of them can drift apart.
 */
enum class AppEnvironment(
    val key: String,
    val xcodeName: String,
    val applicationIdSuffix: String?,
    val appNameSuffix: String,
) {
    DEV(key = "dev", xcodeName = "Dev", applicationIdSuffix = ".dev", appNameSuffix = " Dev"),
    QA(key = "qa", xcodeName = "QA", applicationIdSuffix = ".qa", appNameSuffix = " QA"),
    PROD(key = "prod", xcodeName = "Prod", applicationIdSuffix = null, appNameSuffix = ""),
    ;

    /** Prefix of this environment's keys in env vars and `env.properties`, e.g. `DEV_`. */
    val keyPrefix: String get() = "${key.uppercase()}$KEY_SEPARATOR"

    companion object {
        /** The same property BuildKonfig reads natively. */
        const val GRADLE_PROPERTY = "buildkonfig.flavor"
        private const val KEY_SEPARATOR = "_"
        val DEFAULT = DEV

        fun of(project: Project): AppEnvironment = parse(project.providers.gradleProperty(GRADLE_PROPERTY).orNull)

        /** `null` (property not set) is the default; anything else must be an exact key, or the build stops. */
        fun parse(value: String?): AppEnvironment {
            if (value == null) return DEFAULT
            return entries.firstOrNull { it.key == value } ?: throw GradleException(
                "Unknown environment $GRADLE_PROPERTY='$value'. Use one of: ${entries.joinToString { it.key }} (lowercase).\n" +
                    "Set it in gradle.properties (default), with -P$GRADLE_PROPERTY=<env> (terminal, CI, the .run/ configurations), " +
                    "or through the Xcode configuration (iosApp/Configuration/<Env>.xcconfig).",
            )
        }
    }
}