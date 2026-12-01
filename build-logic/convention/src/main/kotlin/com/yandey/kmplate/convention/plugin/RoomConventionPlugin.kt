package com.yandey.kmplate.convention.plugin

import androidx.room3.gradle.RoomExtension
import com.yandey.kmplate.convention.applyPlugins
import com.yandey.kmplate.convention.kotlinMultiplatform
import com.yandey.kmplate.convention.library
import com.yandey.kmplate.convention.libs
import com.yandey.kmplate.convention.model.CatalogAliases.Libraries
import com.yandey.kmplate.convention.model.CatalogAliases.Plugins
import com.yandey.kmplate.convention.model.GradleConfigurations
import com.yandey.kmplate.convention.model.KotlinCompilerFlags
import com.yandey.kmplate.convention.model.RoomConfig
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType

/** Room 3 + KSP2 + bundled SQLite. Apply after `kmp.library` (only `core:database`). */
class RoomConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        applyPlugins(
            Plugins.KSP,
            Plugins.ROOM,
        )

        extensions.configure<RoomExtension> {
            schemaDirectory(layout.projectDirectory.dir(RoomConfig.SCHEMA_DIRECTORY).asFile.path)
        }

        kotlinMultiplatform {
            // Room's generated `expect object …Constructor` is an expect/actual class (still Beta in Kotlin).
            compilerOptions.freeCompilerArgs.add(KotlinCompilerFlags.EXPECT_ACTUAL_CLASSES)

            sourceSets.commonMain.dependencies {
                api(libs.library(Libraries.ROOM_RUNTIME))
                api(libs.library(Libraries.SQLITE_BUNDLED))
            }

            // One KSP configuration per platform target: kspAndroid, kspIosArm64, kspIosSimulatorArm64.
            targets.configureEach {
                if (platformType != KotlinPlatformType.common) {
                    val kspConfiguration = GradleConfigurations.KSP_PREFIX + targetName.replaceFirstChar(Char::uppercase)
                    dependencies.add(kspConfiguration, libs.library(Libraries.ROOM_COMPILER))
                }
            }
        }
    }
}