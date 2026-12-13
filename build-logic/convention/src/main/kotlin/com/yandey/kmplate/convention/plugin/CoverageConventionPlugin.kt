package com.yandey.kmplate.convention.plugin

import com.yandey.kmplate.convention.applyPlugins
import com.yandey.kmplate.convention.coverage.VerifyLayerCoverageTask
import com.yandey.kmplate.convention.excludeUnmeasurableCode
import com.yandey.kmplate.convention.model.CatalogAliases.Plugins
import com.yandey.kmplate.convention.model.CoverageConfig
import kotlinx.kover.gradle.plugin.dsl.AggregationType
import kotlinx.kover.gradle.plugin.dsl.CoverageUnit
import kotlinx.kover.gradle.plugin.dsl.KoverProjectExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.register
import org.gradle.language.base.plugins.LifecycleBasePlugin

/**
 * Only `:coverage`: the merged Kover report over the modules listed there as `kover(projects.…)`, the line floors per layer
 * ([CoverageConfig.LAYERS], `verifyLayerCoverage`) and the whole-report backstop ([CoverageConfig.MIN_LINE_COVERAGE_PERCENT],
 * `koverVerify`), both in `./gradlew check`.
 * Not the root project: a build-logic plugin on the root classpath can no longer be requested by the modules.
 */
class CoverageConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(LifecycleBasePlugin::class.java)
        applyPlugins(Plugins.KOVER)

        val kover = extensions.getByType<KoverProjectExtension>()
        kover.reports {
            excludeUnmeasurableCode()
            verify.rule { minBound(CoverageConfig.MIN_LINE_COVERAGE_PERCENT, CoverageUnit.LINE, AggregationType.COVERED_PERCENTAGE) }
        }

        val verifyLayers = tasks.register<VerifyLayerCoverageTask>(VERIFY_LAYERS_TASK) {
            group = LifecycleBasePlugin.VERIFICATION_GROUP
            description = "Checks the line-coverage floor of each layer in the merged report."
            dependsOn(KOVER_XML_TASK)
            xmlReport.set(kover.reports.total.xml.xmlFile)
            summaryFile.set(layout.buildDirectory.file(CoverageConfig.LAYER_SUMMARY))
        }

        tasks.named(LifecycleBasePlugin.CHECK_TASK_NAME) { dependsOn(KOVER_VERIFY_TASK, verifyLayers) }
        Unit
    }

    private companion object {
        const val KOVER_VERIFY_TASK = "koverVerify"
        const val KOVER_XML_TASK = "koverXmlReport"
        const val VERIFY_LAYERS_TASK = "verifyLayerCoverage"
    }
}