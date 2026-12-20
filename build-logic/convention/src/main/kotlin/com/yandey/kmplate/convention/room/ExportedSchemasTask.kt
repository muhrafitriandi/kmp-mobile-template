package com.yandey.kmplate.convention.room

import com.yandey.kmplate.convention.kotlinMultiplatform
import com.yandey.kmplate.convention.model.AndroidLint
import com.yandey.kmplate.convention.model.RoomConfig
import com.yandey.kmplate.convention.pathToPackageName
import org.gradle.api.DefaultTask
import org.gradle.api.Project
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.kotlin.dsl.register

/** Writes [ExportedSchemas.kotlinSource] for the committed schema files into a generated `commonTest` source directory. */
@CacheableTask
abstract class GenerateExportedSchemasTask : DefaultTask() {
    /** `schemas/<database class>/<version>.json`; the parent directory names the database. */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val schemaFiles: ConfigurableFileCollection

    @get:Input
    abstract val packageName: Property<String>

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun generate() {
        val schemas = schemaFiles.files.map { ExportedSchemas.parse(database = it.parentFile.name, json = it.readText()) }
        val directory = outputDirectory.get().asFile.resolve(packageName.get().replace('.', '/'))
        directory.deleteRecursively()
        directory.mkdirs()
        directory.resolve(RoomConfig.EXPORTED_SCHEMAS_FILE).writeText(ExportedSchemas.kotlinSource(packageName.get(), schemas))
    }
}

/**
 * The module's exported schemas become `exportedSchemas` in its `commonTest`, for migration tests on every platform.
 * Room's `copyRoomSchemas` runs after the test compilations (their KSP), so a version exported in this build arrives in
 * the next one; a migration test only builds older versions, which are already committed.
 */
internal fun Project.registerExportedSchemas() {
    val schemaDirectory = layout.projectDirectory.dir(RoomConfig.SCHEMA_DIRECTORY)
    val generate = tasks.register<GenerateExportedSchemasTask>(RoomConfig.EXPORTED_SCHEMAS_TASK) {
        description = "Writes the exported Room schemas as Kotlin for this module's migration tests."
        schemaFiles.from(fileTree(schemaDirectory) { include(RoomConfig.SCHEMA_FILES) })
        packageName.set(pathToPackageName())
        outputDirectory.set(layout.buildDirectory.dir(RoomConfig.EXPORTED_SCHEMAS_OUTPUT))
    }
    kotlinMultiplatform {
        sourceSets.commonTest.configure { kotlin.srcDir(generate.flatMap { it.outputDirectory }) }
    }
    // Android Lint reads the test sources as plain paths and loses the task dependency the source directory carries.
    tasks.configureEach {
        if (name.startsWith(AndroidLint.TASK_PREFIX) || name.endsWith(AndroidLint.MODEL_TASK_SUFFIX)) dependsOn(generate)
    }
}