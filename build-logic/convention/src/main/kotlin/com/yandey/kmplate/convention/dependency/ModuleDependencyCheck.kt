package com.yandey.kmplate.convention.dependency

import com.yandey.kmplate.convention.model.QualityConfig
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.artifacts.ProjectDependency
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

    @TaskAction
    fun check() {
        val dependencies = declaredDependencies.get().map {
            val (configuration, path) = it.split(ENTRY_SEPARATOR, limit = 2)
            DeclaredDependency(configuration, path)
        }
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

/** Registers [CheckModuleDependenciesTask] and hooks it into `check`. Reads only this project's own build file: project-isolation safe. */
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
    }
    plugins.withType<LifecycleBasePlugin> {
        tasks.named(LifecycleBasePlugin.CHECK_TASK_NAME) { dependsOn(checkTask) }
    }
}