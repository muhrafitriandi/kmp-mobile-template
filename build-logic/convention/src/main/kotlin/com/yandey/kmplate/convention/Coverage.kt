package com.yandey.kmplate.convention

import com.yandey.kmplate.convention.model.CoverageConfig
import kotlinx.kover.gradle.plugin.dsl.KoverProjectExtension
import kotlinx.kover.gradle.plugin.dsl.KoverReportsConfig
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/**
 * Kover in every KMP module, measuring the Android host tests (Kover can't measure iOS; device-only `*UiTest` /
 * `*IntegrationTest` don't run there). Per-module reports are for monitoring; the floor is verified only on the merged
 * report at the root (`coverage` plugin).
 */
internal fun Project.configureCoverage() {
    extensions.configure<KoverProjectExtension> {
        reports { excludeUnmeasurableCode() }
    }
}

/** The same exclusions for per-module and merged reports, so both show the same numbers for a class. */
internal fun KoverReportsConfig.excludeUnmeasurableCode() {
    filters.excludes {
        classes(CoverageConfig.GENERATED_CLASSES + CoverageConfig.DEVICE_ONLY_CLASSES + CoverageConfig.COMPONENT_FILES)
        packages(CoverageConfig.TEST_SUPPORT_PACKAGES)
        annotatedBy(*CoverageConfig.EXCLUDED_ANNOTATIONS.toTypedArray())
    }
}