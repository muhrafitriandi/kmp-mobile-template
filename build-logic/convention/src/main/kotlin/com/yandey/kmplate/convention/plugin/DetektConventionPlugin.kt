package com.yandey.kmplate.convention.plugin

import com.yandey.kmplate.convention.applyPlugins
import com.yandey.kmplate.convention.model.CatalogAliases.Plugins
import com.yandey.kmplate.convention.model.QualityConfig
import dev.detekt.gradle.Detekt
import dev.detekt.gradle.extensions.DetektExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType

/** Detekt on top of the default rule set, with the project config and an optional per-module baseline. Runs in `check`. */
class DetektConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        applyPlugins(Plugins.DETEKT)

        extensions.configure<DetektExtension> {
            buildUponDefaultConfig.set(true)
            config.setFrom(rootProject.layout.projectDirectory.file(QualityConfig.DETEKT_CONFIG))
            // All KMP source sets (commonMain, androidMain, iosMain, tests) live under src/.
            source.setFrom(layout.projectDirectory.dir(QualityConfig.SOURCE_ROOT))
            val baselineFile = layout.projectDirectory.file(QualityConfig.DETEKT_BASELINE)
            if (baselineFile.asFile.exists()) baseline.set(baselineFile)
        }

        tasks.withType<Detekt>().configureEach {
            reports {
                html.required.set(true)
                sarif.required.set(true)
            }
        }
    }
}