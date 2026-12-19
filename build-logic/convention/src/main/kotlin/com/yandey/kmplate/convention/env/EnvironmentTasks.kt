package com.yandey.kmplate.convention.env

import com.yandey.kmplate.convention.kotlinMultiplatform
import com.yandey.kmplate.convention.libs
import com.yandey.kmplate.convention.model.AndroidLint
import com.yandey.kmplate.convention.model.AppEnvironment
import com.yandey.kmplate.convention.model.CatalogAliases
import com.yandey.kmplate.convention.model.EnvValueType
import com.yandey.kmplate.convention.model.EnvironmentCode
import com.yandey.kmplate.convention.pathToEnvScope
import com.yandey.kmplate.convention.pathToPackageName
import com.yandey.kmplate.convention.version
import org.gradle.api.DefaultTask
import org.gradle.api.Project
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.TaskProvider
import org.gradle.kotlin.dsl.register
import java.io.File

/** Writes [EnvironmentSources.accessorSource]: the module's typed env values. Only names and types are inputs, never values. */
@CacheableTask
abstract class GenerateEnvironmentAccessorTask : DefaultTask() {
    @get:Input
    abstract val packageName: Property<String>

    @get:Input
    abstract val scope: Property<String>

    /** `NAME:TYPE`, one per field. */
    @get:Input
    abstract val fields: ListProperty<String>

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun generate() {
        val fields = fields.get().map { entry ->
            val (name, type) = entry.split(FIELD_SEPARATOR)
            EnvField(name = name, type = EnvValueType.valueOf(type), value = "")
        }
        val className = EnvironmentSources.accessorClassName(scope.get())
        writeSource(outputDirectory, packageName.get(), "$className.kt", EnvironmentSources.accessorSource(packageName.get(), scope.get(), fields))
    }
}

/** Writes [EnvironmentSources.valuesSource]: the app's `EnvironmentConfig` for the active environment. */
@CacheableTask
abstract class GenerateEnvironmentValuesTask : DefaultTask() {
    @get:Input
    abstract val packageName: Property<String>

    @get:Input
    abstract val environment: Property<String>

    @get:Input
    abstract val values: MapProperty<String, String>

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun generate() {
        val source = EnvironmentSources.valuesSource(packageName.get(), environment.get(), values.get())
        writeSource(outputDirectory, packageName.get(), EnvironmentCode.VALUES_FILE, source)
    }
}

/**
 * A module with env keys gets `<Scope>Environment` in its `commonMain` (ADR 0024). Its keys are validated for the active
 * environment while the build is configured, as before, so a missing or malformed key still stops the build early.
 */
internal fun Project.registerEnvironmentAccessor() {
    val scope = pathToEnvScope()
    val fields = resolveEnvironment(scope, AppEnvironment.of(this))
    val generate = tasks.register<GenerateEnvironmentAccessorTask>(EnvironmentCode.ACCESSOR_TASK) {
        description = "Writes this module's typed env values (${EnvironmentSources.accessorClassName(scope)})."
        packageName.set(pathToPackageName())
        this.scope.set(scope)
        this.fields.set(fields.map { it.name + FIELD_SEPARATOR + it.type.name })
        outputDirectory.set(layout.buildDirectory.dir(EnvironmentCode.ACCESSOR_OUTPUT))
    }
    addToCommonMain(generate.flatMap { it.outputDirectory }, generate)
}

/**
 * The app gets `buildEnvironment`: every module's values for the active environment, which it hands to Koin. A key is
 * validated with the scope it belongs to; a scope that no module claims fails here, as in the module it would belong to.
 */
internal fun Project.registerEnvironmentValues() {
    val environment = AppEnvironment.of(this)
    val knownScopes = moduleScopes()
    val fileValues = envFileValues()
    val scopes = EnvironmentConfigResolver(knownScopes).scopesOf(fileValues.keys + knownScopes.flatMap { envVarValues(it).keys })
    val values = scopes.flatMap { scope ->
        resolveEnvironment(scope, environment, knownScopes, fileValues).map { EnvironmentSources.runtimeKey(scope, it.name) to it.value }
    }.toMap()
    val generate = tasks.register<GenerateEnvironmentValuesTask>(EnvironmentCode.VALUES_TASK) {
        description = "Writes the app's EnvironmentConfig for the ${environment.key} environment."
        packageName.set(libs.version(CatalogAliases.Versions.NAMESPACE))
        this.environment.set(environment.key)
        this.values.set(values)
        outputDirectory.set(layout.buildDirectory.dir(EnvironmentCode.VALUES_OUTPUT))
    }
    addToCommonMain(generate.flatMap { it.outputDirectory }, generate)
}

private fun Project.addToCommonMain(directory: Any, generate: TaskProvider<out DefaultTask>) {
    kotlinMultiplatform {
        sourceSets.commonMain.configure { kotlin.srcDir(directory) }
    }
    // Android Lint reads the sources as plain paths and loses the task dependency the source directory carries.
    tasks.configureEach {
        if (name.startsWith(AndroidLint.TASK_PREFIX) || name.endsWith(AndroidLint.MODEL_TASK_SUFFIX)) dependsOn(generate)
    }
}

private fun writeSource(
    outputDirectory: DirectoryProperty,
    packageName: String,
    fileName: String,
    source: String,
) {
    val root = outputDirectory.get().asFile
    root.deleteRecursively()
    val directory = File(root, packageName.replace('.', '/'))
    directory.mkdirs()
    File(directory, fileName).writeText(source)
}

private const val FIELD_SEPARATOR = ":"