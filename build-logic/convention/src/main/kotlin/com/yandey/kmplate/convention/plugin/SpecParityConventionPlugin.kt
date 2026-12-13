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
 * Opt-in, only `core:designsystem` and `core:designsystem-catalog` (ADR 0014): what their spec parity tests need. Parameter names are kept in the Android bytecode
 * (`-java-parameters`) so the test can compare every composable's parameters with `docs/design-system/scripts/spec.js`,
 * the test gets a JSON parser, and the spec file and the launch-screen colors are test inputs (editing them re-runs the tests).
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

        val rootDirectory = isolated.rootProject.projectDirectory
        val specFile = rootDirectory.file(DesignSystemSpec.SPEC_FILE)
        val splashColorFiles = DesignSystemSpec.SPLASH_COLOR_FILES.map(rootDirectory::file)
        tasks.withType<Test>().configureEach {
            inputs.file(specFile).withPathSensitivity(PathSensitivity.RELATIVE).withPropertyName("designSystemSpec")
            inputs.files(splashColorFiles).withPathSensitivity(PathSensitivity.RELATIVE).withPropertyName("splashColors")
        }
    }
}