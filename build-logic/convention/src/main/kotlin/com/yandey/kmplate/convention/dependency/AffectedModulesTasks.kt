package com.yandey.kmplate.convention.dependency

import com.yandey.kmplate.convention.model.AffectedConfig
import com.yandey.kmplate.convention.model.DocumentationConfig
import org.gradle.api.DefaultTask
import org.gradle.api.Project
import org.gradle.api.artifacts.ProjectDependency
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.RegularFile
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.kotlin.dsl.register
import org.gradle.kotlin.dsl.withType
import org.gradle.work.DisableCachingByDefault

/** Records this module for [AffectedModulesTask]: its folder, every project it depends on (tests included) and its selectable test tasks. */
@CacheableTask
abstract class WriteModuleTestInfoTask : DefaultTask() {
    @get:Input
    abstract val modulePath: Property<String>

    @get:Input
    abstract val moduleDir: Property<String>

    @get:Input
    abstract val dependencies: ListProperty<String>

    @get:Input
    abstract val testTasks: ListProperty<String>

    @get:OutputFile
    abstract val infoFile: RegularFileProperty

    @TaskAction
    fun write() {
        val info = ModuleInfo(modulePath.get(), moduleDir.get(), dependencies.get().toSet(), testTasks.get().toSet())
        infoFile.get().asFile.writeText(AffectedModules.format(info).joinToString("\n"))
    }
}

/**
 * Writes the modules that have [testTask] and that the files in [changedFiles] can affect, one path per line, and logs
 * them. A PR run of the device or simulator tests runs `<path>:<testTask>` for each line only ([AffectedModules]).
 */
@DisableCachingByDefault(because = "Reads the changed files of a pull request; cheap to run")
abstract class AffectedModulesTask : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val moduleInfoFiles: ConfigurableFileCollection

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val changedFiles: RegularFileProperty

    @get:Input
    abstract val testTask: Property<String>

    @get:OutputFile
    abstract val outputFile: RegularFileProperty

    @TaskAction
    fun select() {
        val task = testTask.get()
        require(task in AffectedConfig.TEST_TASKS) { "${AffectedConfig.TEST_TASK_PROPERTY} must be one of ${AffectedConfig.TEST_TASKS}, not '$task'." }
        val modules = moduleInfoFiles.files.map { AffectedModules.parse(it.readLines()) }
        val affected = AffectedModules.affected(changedFiles.get().asFile.readLines(), modules)
        val selected = AffectedModules.withTestTask(affected, modules, task)
        outputFile.get().asFile.writeText(selected.joinToString("\n"))
        logger.lifecycle("$task in ${selected.size} of ${modules.count { task in it.testTasks }} modules: ${selected.ifEmpty { listOf("none") }.joinToString()}")
    }
}

/** Registers [WriteModuleTestInfoTask] in this module. Reads only this project's own state: project-isolation safe. */
internal fun Project.registerModuleTestInfo() {
    val projectPath = path
    val relativeDir = layout.projectDirectory.asFile.relativeTo(isolated.rootProject.projectDirectory.asFile).invariantSeparatorsPath
    tasks.register<WriteModuleTestInfoTask>(AffectedConfig.INFO_TASK) {
        description = "Records this module's folder, project dependencies and device/simulator test tasks for ${AffectedConfig.AFFECTED_TASK}."
        modulePath.set(projectPath)
        moduleDir.set(relativeDir)
        // Runs when the task graph is built, after every build file is evaluated, so all declarations and tasks are in.
        dependencies.set(configurations.flatMap { it.dependencies.withType<ProjectDependency>().map(ProjectDependency::getPath) }.distinct())
        testTasks.set(project.tasks.names.filter { it in AffectedConfig.TEST_TASKS })
        infoFile.set(moduleTestInfoFile(projectPath))
    }
}

/** Every module's info file sits in one shared folder under the root build directory, like the module-graph edges. */
internal fun Project.moduleTestInfoFile(modulePath: String): RegularFile = isolated.rootProject.projectDirectory.dir(DocumentationConfig.ROOT_BUILD_DIR)
    .dir(AffectedConfig.INFO_DIR)
    .file(modulePath.removePrefix(":").replace(':', '_') + AffectedConfig.INFO_EXTENSION)