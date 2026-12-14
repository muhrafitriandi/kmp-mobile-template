package com.yandey.kmplate.convention.plugin

import com.yandey.kmplate.convention.applyPlugins
import com.yandey.kmplate.convention.dependency.AffectedModulesTask
import com.yandey.kmplate.convention.dependency.CheckModuleDependenciesTask
import com.yandey.kmplate.convention.dependency.CheckModuleGraphTask
import com.yandey.kmplate.convention.dependency.GenerateModuleGraphTask
import com.yandey.kmplate.convention.dependency.moduleGraphEdgesFile
import com.yandey.kmplate.convention.dependency.moduleTestInfoFile
import com.yandey.kmplate.convention.model.AffectedConfig
import com.yandey.kmplate.convention.model.CatalogAliases.Plugins
import com.yandey.kmplate.convention.model.DocumentationConfig
import com.yandey.kmplate.convention.model.ModuleKind
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.register
import org.gradle.language.base.plugins.LifecycleBasePlugin

/**
 * Only `:documentation`. Aggregates the Dokka API docs of every shipped library module (`./gradlew :documentation:dokkaGenerate`)
 * and keeps the module graph in `docs/ARCHITECTURE.md` in sync with the build (`generateModuleGraph`, checked in `check`).
 * It also owns `affectedModules`, which picks the modules a PR's device and simulator tests run for ([AffectedModulesTask]).
 * Modules are found from their paths ([ModuleKind]), so a new core or feature module needs no edit here.
 */
class DocumentationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(LifecycleBasePlugin::class.java)
        applyPlugins(Plugins.DOKKA)

        // Only the paths of the other projects are read, never their state.
        val modules = rootProject.subprojects.mapNotNull { project -> ModuleKind.of(project.path)?.let { project.path to it } }
        modules.filter { (_, kind) -> kind.isShippedLibrary }.forEach { (path, _) ->
            dependencies.add(DocumentationConfig.DOKKA_CONFIGURATION, project(path))
        }

        val edgeFiles = files(modules.map { (path, _) -> moduleGraphEdgesFile(path) })
        val producers = modules.map { (path, _) -> "$path:${CheckModuleDependenciesTask.NAME}" }
        val architectureDoc = isolated.rootProject.projectDirectory.file(DocumentationConfig.ARCHITECTURE_DOC)

        val generateTask = tasks.register<GenerateModuleGraphTask>(DocumentationConfig.GENERATE_GRAPH_TASK) {
            group = DOCUMENTATION_GROUP
            description = "Writes the module graph (Mermaid) into ${DocumentationConfig.ARCHITECTURE_DOC}."
            dependsOn(producers)
            this.edgeFiles.from(edgeFiles)
            this.architectureDoc.set(architectureDoc)
        }
        val checkTask = tasks.register<CheckModuleGraphTask>(DocumentationConfig.CHECK_GRAPH_TASK) {
            group = LifecycleBasePlugin.VERIFICATION_GROUP
            description = "Fails when the module graph in ${DocumentationConfig.ARCHITECTURE_DOC} differs from the project dependencies."
            mustRunAfter(generateTask)
            dependsOn(producers)
            this.edgeFiles.from(edgeFiles)
            this.architectureDoc.set(architectureDoc)
            reportFile.set(layout.buildDirectory.file(DocumentationConfig.CHECK_GRAPH_REPORT))
        }
        tasks.named(LifecycleBasePlugin.CHECK_TASK_NAME) { dependsOn(checkTask) }

        val rootDir = isolated.rootProject.projectDirectory
        tasks.register<AffectedModulesTask>(AffectedConfig.AFFECTED_TASK) {
            group = LifecycleBasePlugin.VERIFICATION_GROUP
            description = "Writes the modules with -P${AffectedConfig.TEST_TASK_PROPERTY} that the files in -P${AffectedConfig.CHANGED_FILES_PROPERTY} can affect."
            dependsOn(modules.map { (path, _) -> "$path:${AffectedConfig.INFO_TASK}" })
            moduleInfoFiles.from(modules.map { (path, _) -> moduleTestInfoFile(path) })
            changedFiles.fileProvider(providers.gradleProperty(AffectedConfig.CHANGED_FILES_PROPERTY).map { rootDir.file(it).asFile })
            testTask.set(providers.gradleProperty(AffectedConfig.TEST_TASK_PROPERTY))
            outputFile.set(
                rootDir.dir(DocumentationConfig.ROOT_BUILD_DIR).dir(AffectedConfig.OUTPUT_DIR).file(providers.gradleProperty(AffectedConfig.TEST_TASK_PROPERTY).map { "$it.txt" }),
            )
        }
        Unit
    }

    private val ModuleKind.isShippedLibrary: Boolean
        get() = !isTestOnly && this != ModuleKind.App && this != ModuleKind.AndroidApp && this != ModuleKind.BaselineProfile

    private companion object {
        const val DOCUMENTATION_GROUP = "documentation"
    }
}