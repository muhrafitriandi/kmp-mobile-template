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
import com.yandey.kmplate.convention.room.registerExportedSchemas
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.plugin.KotlinCompilation
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType

/**
 * Room 3 + KSP2 + bundled SQLite. Apply after `kmp.library` (only `core:database`). The exported schemas are also
 * written as Kotlin into `commonTest` (`exportedSchemas`), so migration tests build an old version from them.
 */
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

            // One KSP configuration per platform compilation: kspAndroid, kspIosArm64, … plus the test ones (kspAndroidDeviceTest,
            // kspIosSimulatorArm64Test, …), so a test-only @Database in commonTest gets its generated constructor too.
            targets.configureEach {
                if (platformType != KotlinPlatformType.common) {
                    val targetPart = targetName.replaceFirstChar(Char::uppercase)
                    compilations.configureEach {
                        val compilationPart = if (name == KotlinCompilation.MAIN_COMPILATION_NAME) "" else name.replaceFirstChar(Char::uppercase)
                        dependencies.add(GradleConfigurations.KSP_PREFIX + targetPart + compilationPart, libs.library(Libraries.ROOM_COMPILER))
                    }
                }
            }
        }

        registerExportedSchemas()
    }
}