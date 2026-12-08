package com.yandey.kmplate.convention

import com.yandey.kmplate.convention.model.ComposeCompilerReports
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.compose.compiler.gradle.ComposeCompilerGradlePluginExtension
import org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask

/**
 * Compose compiler reports and metrics, off by default: `-P[ComposeCompilerReports.GRADLE_PROPERTY]=true` writes them to
 * `<module>/build/[ComposeCompilerReports.DIRECTORY]/`. Read `*-classes.txt` (unstable classes) and `*-composables.txt`
 * (non-skippable composables) before adding a stability config file: see `kmp-compose-architecture`.
 */
internal fun Project.configureComposeCompilerReports() {
    if (!ComposeCompilerReports.isEnabled(providers.gradleProperty(ComposeCompilerReports.GRADLE_PROPERTY).orNull)) return

    extensions.configure<ComposeCompilerGradlePluginExtension> {
        val directory = layout.buildDirectory.dir(ComposeCompilerReports.DIRECTORY)
        reportsDestination.set(directory)
        metricsDestination.set(directory)
    }

    // The destinations are not task outputs: an up-to-date or cached compile would write no report at all.
    tasks.withType(KotlinCompilationTask::class.java).configureEach {
        outputs.upToDateWhen { false }
        outputs.doNotCacheIf("Compose compiler reports are on") { true }
    }
}