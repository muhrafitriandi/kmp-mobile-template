package com.yandey.kmplate.convention.dependency

import com.yandey.kmplate.convention.model.DocumentationConfig
import com.yandey.kmplate.convention.model.QualityConfig
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.artifacts.ProjectDependency
import org.gradle.api.file.RegularFile
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction
import org.gradle.kotlin.dsl.register
import org.gradle.kotlin.dsl.withType
import org.gradle.language.base.plugins.LifecycleBasePlugin

/** Fails when this module declares a `project(...)` dependency the `kmp-module-structure` matrix forbids. Runs in `check`. */
@CacheableTask
abstract class CheckModuleDependenciesTask : DefaultTask() {
    @get:Input
    abstract val modulePath: Property<String>

    /** `configuration|projectPath`, one entry per declared project dependency. */
    @get:Input
    abstract val declaredDependencies: ListProperty<String>

    @get:OutputFile
    abstract val reportFile: RegularFileProperty

    /** This module's main (non-test) edges for the module graph (`generateModuleGraph` in `:documentation`). */
    @get:OutputFile
    abstract val edgesFile: RegularFileProperty

    @TaskAction
    fun check() {
        val dependencies = declaredDependencies.get().map {
            val (configuration, path) = it.split(ENTRY_SEPARATOR, limit = 2)
            DeclaredDependency(configuration, path)
        }
        val edges = dependencies.filter { ModuleGraph.isMainConfiguration(it.configuration) }.map { Edge(modulePath.get(), it.targetPath) }.toSortedSet(compareBy(Edge::to))
        edgesFile.get().asFile.writeText(edges.joinToString(separator = "\n"))
        val violations = DependencyRules.violations(modulePath.get(), dependencies)
        reportFile.get().asFile.writeText(violations.joinToString(separator = "\n"))
        if (violations.isNotEmpty()) {
            throw GradleException("Module dependency rules broken (kmp-module-structure, an exception needs an ADR):\n" + violations.joinToString("\n") { "  - $it" })
        }
    }

    internal companion object {
        const val NAME = "checkModuleDependencies"
        const val ENTRY_SEPARATOR = "|"
    }
}

/** Registers [CheckModuleDependenciesTask] and hooks it into `check`, plus this module's [WriteModuleTestInfoTask]. Reads only this project's own build file: project-isolation safe. */
internal fun Project.registerModuleDependencyCheck() {
    val projectPath = path
    val checkTask = tasks.register<CheckModuleDependenciesTask>(CheckModuleDependenciesTask.NAME) {
        group = LifecycleBasePlugin.VERIFICATION_GROUP
        description = "Checks this module's project dependencies against the kmp-module-structure matrix."
        modulePath.set(projectPath)
        // Runs when the task graph is built, after every build file is evaluated, so all declarations are in.
        declaredDependencies.set(
            configurations.flatMap { configuration ->
                configuration.dependencies.withType<ProjectDependency>().map { configuration.name + CheckModuleDependenciesTask.ENTRY_SEPARATOR + it.path }
            },
        )
        reportFile.set(layout.buildDirectory.file(QualityConfig.MODULE_DEPENDENCIES_REPORT))
        edgesFile.set(moduleGraphEdgesFile(projectPath))
    }
    plugins.withType<LifecycleBasePlugin> {
        tasks.named(LifecycleBasePlugin.CHECK_TASK_NAME) { dependsOn(checkTask) }
    }
    registerModuleTestInfo()
}

/**
 * One shared folder for every module's edge file, so `:documentation` reads them without touching other projects' state.
 * shortcut: assumes the root build directory is the default `build/`; read it from the root project if that ever changes.
 */
internal fun Project.moduleGraphEdgesFile(modulePath: String): RegularFile = isolated.rootProject.projectDirectory.dir(DocumentationConfig.ROOT_BUILD_DIR)
    .dir(DocumentationConfig.EDGES_DIR)
    .file(modulePath.removePrefix(":").replace(':', '_') + DocumentationConfig.EDGES_EXTENSION)