package com.yandey.kmplate.convention.model

import org.gradle.api.GradleException
import org.gradle.api.Project

/**
 * The build environments. One Gradle property ([GRADLE_PROPERTY]) selects the environment for
 * BuildKonfig (every module) and for the Android app identity, so the two can never drift apart.
 */
enum class AppEnvironment(
    val key: String,
    val applicationIdSuffix: String?,
    val appNameSuffix: String,
) {
    DEV(key = "dev", applicationIdSuffix = ".dev", appNameSuffix = " Dev"),
    QA(key = "qa", applicationIdSuffix = ".qa", appNameSuffix = " QA"),
    PROD(key = "prod", applicationIdSuffix = null, appNameSuffix = ""),
    ;

    /** Prefix of this environment's keys in env vars and `env.properties`, e.g. `DEV_`. */
    val keyPrefix: String get() = "${key.uppercase()}$KEY_SEPARATOR"

    companion object {
        /** The same property BuildKonfig reads natively. */
        const val GRADLE_PROPERTY = "buildkonfig.flavor"
        private const val KEY_SEPARATOR = "_"
        val DEFAULT = DEV

        fun of(project: Project): AppEnvironment {
            val value = project.providers.gradleProperty(GRADLE_PROPERTY).orNull ?: return DEFAULT
            return entries.firstOrNull { it.key == value }
                ?: throw GradleException("Unknown $GRADLE_PROPERTY '$value'. Use one of: ${entries.joinToString { it.key }}")
        }
    }
}