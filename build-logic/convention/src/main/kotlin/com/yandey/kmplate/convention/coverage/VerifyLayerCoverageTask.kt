package com.yandey.kmplate.convention.coverage

import com.yandey.kmplate.convention.model.CoverageConfig
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

/** Fails `check` when a layer of the merged report is below its floor, or a package belongs to no layer (`kmp-kover-setup`). */
@CacheableTask
abstract class VerifyLayerCoverageTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val xmlReport: RegularFileProperty

    @get:OutputFile
    abstract val summaryFile: RegularFileProperty

    @TaskAction
    fun verify() {
        val report = LayerCoverage.evaluate(LayerCoverage.parsePackages(xmlReport.get().asFile), CoverageConfig.LAYERS)
        val summary = report.render()
        summaryFile.get().asFile.writeText(summary)
        logger.lifecycle(summary.trimEnd())
        if (!report.passed) {
            throw GradleException(
                "Line coverage per layer failed (see above). Add tests for the layer below its floor, or add an unclassified " +
                    "package to a layer in CoverageConfig.LAYERS.",
            )
        }
    }
}