package com.yandey.kmplate.convention.plugin

import com.codingfeline.buildkonfig.compiler.FieldSpec
import com.codingfeline.buildkonfig.gradle.BuildKonfigExtension
import com.yandey.kmplate.convention.applyPlugins
import com.yandey.kmplate.convention.env.EnvironmentConfigResolver
import com.yandey.kmplate.convention.env.GeneratedFields
import com.yandey.kmplate.convention.env.envFileValues
import com.yandey.kmplate.convention.env.envVarValues
import com.yandey.kmplate.convention.env.moduleScopes
import com.yandey.kmplate.convention.model.AppEnvironment
import com.yandey.kmplate.convention.model.CatalogAliases.Plugins
import com.yandey.kmplate.convention.model.EnvFiles
import com.yandey.kmplate.convention.model.EnvValueType
import com.yandey.kmplate.convention.pathToEnvScope
import com.yandey.kmplate.convention.pathToPackageName
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/**
 * Generates `BuildKonfig` with only this module's keys for the active environment (`buildkonfig.flavor`), plus
 * [GeneratedFields.ENVIRONMENT].
 * Keys: `<ENV>_<SCOPE>_<NAME>_<TYPE>` or global `<SCOPE>_<NAME>_<TYPE>`, from env vars (win) and `env.properties`.
 * Every rule lives in [EnvironmentConfigResolver]; any problem fails configuration with the full list.
 */
class BuildKonfigConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        applyPlugins(Plugins.BUILDKONFIG)

        val scope = pathToEnvScope()
        val environment = AppEnvironment.of(this)
        val resolution = EnvironmentConfigResolver(knownScopes = moduleScopes()).resolve(
            scope = scope,
            activeEnvironment = environment,
            fileValues = envFileValues(),
            envVarValues = envVarValues(scope),
        )
        if (resolution.problems.isNotEmpty()) {
            throw GradleException(
                "Invalid environment config for $path (${environment.name}, ${EnvFiles.ENV_PROPERTIES} / env vars):\n" +
                    resolution.problems.joinToString(separator = "\n") { " - $it" },
            )
        }

        extensions.configure<BuildKonfigExtension> {
            packageName.set(pathToPackageName())
            defaultConfigs {
                resolution.fields.forEach { buildConfigField(it.type.fieldSpecType, it.name, it.value) }
                buildConfigField(FieldSpec.Type.STRING, GeneratedFields.ENVIRONMENT, environment.key)
            }
        }
    }

    /** Scopes of every real module (one with a build file), so keys go to the longest matching scope and typos are caught. */
    private val EnvValueType.fieldSpecType: FieldSpec.Type
        get() = when (this) {
            EnvValueType.STRING -> FieldSpec.Type.STRING
            EnvValueType.BOOLEAN -> FieldSpec.Type.BOOLEAN
            EnvValueType.INT -> FieldSpec.Type.INT
            EnvValueType.LONG -> FieldSpec.Type.LONG
        }
}