package com.yandey.kmplate.convention.env

import com.yandey.kmplate.convention.model.AppEnvironment
import com.yandey.kmplate.convention.model.EnvFiles
import com.yandey.kmplate.convention.pathToEnvScope
import org.gradle.api.GradleException
import org.gradle.api.Project
import java.util.Properties

/** Every module's env scope (`CORE_NETWORK`, …), so a key belongs to the longest matching module. */
internal fun Project.moduleScopes(): Set<String> = rootProject.allprojects
    .filter { it != rootProject && it.buildFile.exists() }
    .map { it.pathToEnvScope() }
    .toSet()

/** `env.properties` at the root (git-ignored), or nothing. Read through providers, so the configuration cache tracks it. */
internal fun Project.envFileValues(): Map<String, String> {
    val content = providers.fileContents(rootProject.layout.projectDirectory.file(EnvFiles.ENV_PROPERTIES)).asText.orNull
        ?: return emptyMap()
    val properties = Properties().apply { content.reader().use(::load) }
    return properties.stringPropertyNames().associateWith(properties::getProperty)
}

/** Environment variables of [scope] (any environment, or global); they win over `env.properties`. */
internal fun Project.envVarValues(scope: String): Map<String, String> {
    val prefixes = AppEnvironment.entries.map { it.keyPrefix + scope } + scope
    return prefixes.fold(emptyMap()) { values, prefix ->
        values + providers.environmentVariablesPrefixedBy(prefix).get()
    }
}

/** [scope]'s fields for [environment], or a build failure that lists every problem. */
internal fun Project.resolveEnvironment(
    scope: String,
    environment: AppEnvironment,
    knownScopes: Set<String> = moduleScopes(),
    fileValues: Map<String, String> = envFileValues(),
): List<EnvField> {
    val resolution = EnvironmentConfigResolver(knownScopes).resolve(
        scope = scope,
        activeEnvironment = environment,
        fileValues = fileValues,
        envVarValues = envVarValues(scope),
    )
    if (resolution.problems.isNotEmpty()) {
        throw GradleException(
            "Invalid environment config for scope $scope (${environment.name}, ${EnvFiles.ENV_PROPERTIES} / env vars):\n" +
                resolution.problems.joinToString(separator = "\n") { " - $it" },
        )
    }
    return resolution.fields
}