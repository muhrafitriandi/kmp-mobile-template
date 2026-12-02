package com.yandey.kmplate.convention.plugin

import com.yandey.kmplate.convention.androidLibraryTarget
import com.yandey.kmplate.convention.kotlinMultiplatform
import com.yandey.kmplate.convention.library
import com.yandey.kmplate.convention.libs
import com.yandey.kmplate.convention.model.AndroidTesting
import com.yandey.kmplate.convention.model.CatalogAliases.Libraries
import com.yandey.kmplate.convention.model.DesignSystemSpec
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.withType

/**
 * Opt-in, only `core:designsystem`: what its spec parity test needs. Parameter names are kept in the Android bytecode
 * (`-java-parameters`) so the test can compare every composable's parameters with `docs/design-system/scripts/spec.js`,
 * the test gets a JSON parser, and the spec file is a test input (editing the spec re-runs the test).
 */
class SpecParityConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        androidLibraryTarget {
            compilerOptions.javaParameters.set(true)
        }

        kotlinMultiplatform {
            sourceSets.getByName(AndroidTesting.HOST_TEST_SOURCE_SET).dependencies {
                implementation(libs.library(Libraries.KOTLINX_SERIALIZATION_JSON))
            }
        }

        val specFile = isolated.rootProject.projectDirectory.file(DesignSystemSpec.SPEC_FILE)
        tasks.withType<Test>().configureEach {
            inputs.file(specFile).withPathSensitivity(PathSensitivity.RELATIVE).withPropertyName("designSystemSpec")
        }
    }
}