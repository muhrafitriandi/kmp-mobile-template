package com.yandey.kmplate.convention.plugin

import com.yandey.kmplate.convention.applyPlugins
import com.yandey.kmplate.convention.intVersion
import com.yandey.kmplate.convention.library
import com.yandey.kmplate.convention.libs
import com.yandey.kmplate.convention.model.ArchitectureScope
import com.yandey.kmplate.convention.model.CatalogAliases.Libraries
import com.yandey.kmplate.convention.model.CatalogAliases.Plugins
import com.yandey.kmplate.convention.model.CatalogAliases.Versions
import com.yandey.kmplate.convention.model.GradleConfigurations
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension

/**
 * Opt-in: a JVM test module that runs Konsist architecture tests over the whole repo's sources (only `:architecture-test`).
 * Runs in `check`; every source file is a test input, so the tests re-run whenever any of them changes.
 */
class KonsistConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        applyPlugins(
            Plugins.KOTLIN_JVM,
            Plugins.CONVENTION_KTLINT,
            Plugins.CONVENTION_DETEKT,
        )

        extensions.configure<KotlinJvmProjectExtension> {
            jvmToolchain(libs.intVersion(Versions.JVM_TARGET))
        }

        dependencies {
            add(GradleConfigurations.TEST_IMPLEMENTATION, libs.library(Libraries.KOTLIN_TEST))
            add(GradleConfigurations.TEST_IMPLEMENTATION, libs.library(Libraries.KOTEST_ASSERTIONS_CORE))
            add(GradleConfigurations.TEST_IMPLEMENTATION, libs.library(Libraries.KONSIST))
        }

        val sources = fileTree(isolated.rootProject.projectDirectory) { include(ArchitectureScope.SOURCE_GLOBS) }
        val resources = fileTree(isolated.rootProject.projectDirectory) { include(ArchitectureScope.RESOURCE_GLOBS) }
        tasks.withType<Test>().configureEach {
            useJUnitPlatform()
            inputs.files(sources).withPathSensitivity(PathSensitivity.RELATIVE).withPropertyName("architectureSources")
            inputs.files(resources).withPathSensitivity(PathSensitivity.RELATIVE).withPropertyName("architectureResources")
        }
    }
}