package com.yandey.kmplate.convention.dependency

import com.yandey.kmplate.convention.model.DocumentationConfig
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault
import java.io.File

/** The edge files of the current modules, rendered as Mermaid. Line endings don't count: git may check the doc out with CRLF. */
private fun renderGraph(edgeFiles: Set<File>): String = ModuleGraph.mermaid(edgeFiles.flatMap { ModuleGraph.parseEdges(it.readLines()) }.toSet())

private fun File.readNormalized(): String = readText().replace("\r\n", "\n")

private fun File.withGraph(graph: String): String =
    ModuleGraph.replaceBetweenMarkers(readNormalized(), DocumentationConfig.GRAPH_START_MARKER, DocumentationConfig.GRAPH_END_MARKER, graph)

/** Writes the module graph into `docs/ARCHITECTURE.md` between the module-graph markers. Run it after adding or rewiring a module. */
@DisableCachingByDefault(because = "Writes a committed source file")
abstract class GenerateModuleGraphTask : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val edgeFiles: ConfigurableFileCollection

    @get:OutputFile
    abstract val architectureDoc: RegularFileProperty

    @TaskAction
    fun generate() {
        val doc = architectureDoc.get().asFile
        doc.writeText(doc.withGraph(renderGraph(edgeFiles.files)))
    }
}

/** Fails `check` when the graph in `docs/ARCHITECTURE.md` differs from the real project dependencies. */
@CacheableTask
abstract class CheckModuleGraphTask : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val edgeFiles: ConfigurableFileCollection

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val architectureDoc: RegularFileProperty

    @get:OutputFile
    abstract val reportFile: RegularFileProperty

    @TaskAction
    fun check() {
        val doc = architectureDoc.get().asFile
        val upToDate = doc.withGraph(renderGraph(edgeFiles.files)) == doc.readNormalized()
        reportFile.get().asFile.writeText(if (upToDate) "" else "stale")
        if (!upToDate) {
            throw GradleException(
                "The module graph in ${DocumentationConfig.ARCHITECTURE_DOC} differs from the project dependencies. " +
                    "Run ./gradlew ${DocumentationConfig.GENERATE_GRAPH_TASK} and commit the result.",
            )
        }
    }
}