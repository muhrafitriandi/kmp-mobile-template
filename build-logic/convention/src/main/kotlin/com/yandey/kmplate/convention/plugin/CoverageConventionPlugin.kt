package com.yandey.kmplate.convention.plugin

import com.yandey.kmplate.convention.applyPlugins
import com.yandey.kmplate.convention.excludeUnmeasurableCode
import com.yandey.kmplate.convention.model.CatalogAliases.Plugins
import com.yandey.kmplate.convention.model.CoverageConfig
import kotlinx.kover.gradle.plugin.dsl.AggregationType
import kotlinx.kover.gradle.plugin.dsl.CoverageUnit
import kotlinx.kover.gradle.plugin.dsl.KoverProjectExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.language.base.plugins.LifecycleBasePlugin

/**
 * Only `:coverage`: the merged Kover report over the modules listed there as `kover(projects.…)`, and the single
 * line-coverage floor ([CoverageConfig.MIN_LINE_COVERAGE_PERCENT]) checked by `koverVerify` in `./gradlew check`.
 * Not the root project: a build-logic plugin on the root classpath can no longer be requested by the modules.
 */
class CoverageConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(LifecycleBasePlugin::class.java)
        applyPlugins(Plugins.KOVER)

        extensions.configure<KoverProjectExtension> {
            reports {
                excludeUnmeasurableCode()
                verify.rule { minBound(CoverageConfig.MIN_LINE_COVERAGE_PERCENT, CoverageUnit.LINE, AggregationType.COVERED_PERCENTAGE) }
            }
        }

        tasks.named(LifecycleBasePlugin.CHECK_TASK_NAME) { dependsOn(KOVER_VERIFY_TASK) }
        Unit
    }

    private companion object {
        const val KOVER_VERIFY_TASK = "koverVerify"
    }
}