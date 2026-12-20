package com.yandey.kmplate.convention.env

import com.yandey.kmplate.convention.model.AppEnvironment
import com.yandey.kmplate.convention.model.EnvFiles
import com.yandey.kmplate.convention.model.ReleaseSigning
import com.yandey.kmplate.convention.pathToEnvScope
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.provider.Provider
import java.util.Properties

/** Every module's env scope (`CORE_NETWORK`, …), so a key belongs to the longest matching module. */
internal fun Project.moduleScopes(): Set<String> = rootProject.allprojects
    .filter { it != rootProject && it.buildFile.exists() }
    .map { it.pathToEnvScope() }
    .toSet()

/** The app's values in `env.properties`: every key but the build-only ones, which never reach generated code. */
internal fun Project.envFileValues(): Map<String, String> = readEnvFile().withoutBuildOnlyKeys()

/** The build-only keys of `env.properties`: the release signing values ([ReleaseSigning.VARIABLES]), read only by the build. */
internal fun Project.buildOnlyEnvFileValues(): Map<String, String> = readEnvFile().filterKeys(ReleaseSigning.VARIABLES::contains)

internal fun Map<String, String>.withoutBuildOnlyKeys(): Map<String, String> = this - ReleaseSigning.VARIABLES.toSet()

/** `env.properties` at the root (git-ignored), or nothing. Read through providers, so the configuration cache tracks it. */
private fun Project.readEnvFile(): Map<String, String> {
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
): List<EnvField> = resolveOrFail(scope, environment, knownScopes, fileValues, envVarValues(scope))

/**
 * Every module's values for [environment], keyed as the generated accessors read them. Resolved only when a task asks,
 * so building one environment (`qaDebug`) never needs another environment's values. A key is validated with the scope
 * it belongs to, so a missing or malformed one fails as it does in its module.
 */
internal fun Project.environmentValues(environment: AppEnvironment): Provider<Map<String, String>> {
    val knownScopes = moduleScopes()
    val fileValues = envFileValues()
    val envVars = knownScopes.associateWith { envVarValues(it) }
    return providers.provider {
        val keys = fileValues.keys + envVars.values.flatMap { it.keys }
        EnvironmentConfigResolver(knownScopes).scopesOf(keys).flatMap { scope ->
            resolveOrFail(scope, environment, knownScopes, fileValues, envVars[scope].orEmpty())
                .map { EnvironmentSources.runtimeKey(scope, it.name) to it.value }
        }.toMap()
    }
}

private fun resolveOrFail(
    scope: String,
    environment: AppEnvironment,
    knownScopes: Set<String>,
    fileValues: Map<String, String>,
    envVarValues: Map<String, String>,
): List<EnvField> {
    val resolution = EnvironmentConfigResolver(knownScopes).resolve(
        scope = scope,
        activeEnvironment = environment,
        fileValues = fileValues,
        envVarValues = envVarValues,
    )
    if (resolution.problems.isNotEmpty()) {
        throw GradleException(
            "Invalid environment config for scope $scope (${environment.name}, ${EnvFiles.ENV_PROPERTIES} / env vars):\n" +
                resolution.problems.joinToString(separator = "\n") { " - $it" },
        )
    }
    return resolution.fields
}