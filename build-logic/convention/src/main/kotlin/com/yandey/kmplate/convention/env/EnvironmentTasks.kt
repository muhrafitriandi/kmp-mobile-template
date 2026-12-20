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
import org.gradle.api.Task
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

/** Writes [EnvironmentSources.valuesSource]: an `EnvironmentConfig` for one environment, as [propertyName] in [fileName]. */
@CacheableTask
abstract class GenerateEnvironmentValuesTask : DefaultTask() {
    @get:Input
    abstract val packageName: Property<String>

    @get:Input
    abstract val propertyName: Property<String>

    @get:Input
    abstract val fileName: Property<String>

    @get:Input
    abstract val environment: Property<String>

    @get:Input
    abstract val values: MapProperty<String, String>

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun generate() {
        val source = EnvironmentSources.valuesSource(packageName.get(), propertyName.get(), environment.get(), values.get())
        writeSource(outputDirectory, packageName.get(), fileName.get(), source)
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
 * `generate<name>EnvironmentValues`: [environment]'s values as `internal val <property>` in the app's package. The caller
 * picks the output: a variant's generated sources (`:androidApp`) or a source set's directory (`:composeApp`).
 */
internal fun Project.registerEnvironmentValues(
    name: String,
    environment: AppEnvironment,
    property: String,
    file: String,
): TaskProvider<GenerateEnvironmentValuesTask> = tasks.register<GenerateEnvironmentValuesTask>(
    EnvironmentCode.VALUES_TASK_PREFIX + name.replaceFirstChar(Char::uppercase) + EnvironmentCode.VALUES_TASK_SUFFIX,
) {
    description = "Writes $property, the ${environment.key} environment's EnvironmentConfig."
    packageName.set(libs.version(CatalogAliases.Versions.NAMESPACE))
    propertyName.set(property)
    fileName.set(file)
    this.environment.set(environment.key)
    values.set(environmentValues(environment))
}

/**
 * `:composeApp`'s values, for the environment of the property: `buildEnvironment` in `iosMain`, which the iOS app starts
 * Koin with (the Xcode scheme passes its environment), and `testEnvironment` in `commonTest`. Android's are per flavor,
 * in `:androidApp`, so no Android build carries these.
 */
internal fun Project.registerSharedEnvironmentValues() {
    val environment = AppEnvironment.of(this)
    val ios = registerEnvironmentValues(IOS_MAIN, environment, EnvironmentCode.APP_VALUES_PROPERTY, EnvironmentCode.APP_VALUES_FILE)
    val test = registerEnvironmentValues(COMMON_TEST, environment, EnvironmentCode.TEST_VALUES_PROPERTY, EnvironmentCode.TEST_VALUES_FILE)
    mapOf(IOS_MAIN to ios, COMMON_TEST to test).forEach { (sourceSet, generate) ->
        generate.configure { outputDirectory.set(layout.buildDirectory.dir("${EnvironmentCode.VALUES_OUTPUT}/$sourceSet/kotlin")) }
        kotlinMultiplatform {
            sourceSets.matching { it.name == sourceSet }.configureEach { kotlin.srcDir(generate.flatMap { it.outputDirectory }) }
        }
    }
    // Android Lint also reads the test sources (see addToCommonMain).
    tasks.configureEach {
        if (isAndroidLint()) dependsOn(test)
    }
}

private fun Project.addToCommonMain(directory: Any, generate: TaskProvider<out DefaultTask>) {
    kotlinMultiplatform {
        sourceSets.commonMain.configure { kotlin.srcDir(directory) }
    }
    // Android Lint reads the sources as plain paths and loses the task dependency the source directory carries.
    tasks.configureEach {
        if (isAndroidLint()) dependsOn(generate)
    }
}

private fun Task.isAndroidLint(): Boolean = name.startsWith(AndroidLint.TASK_PREFIX) || name.endsWith(AndroidLint.MODEL_TASK_SUFFIX)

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
private const val IOS_MAIN = "iosMain"
private const val COMMON_TEST = "commonTest"