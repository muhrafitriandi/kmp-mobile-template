package com.yandey.kmplate.convention.plugin

import com.yandey.kmplate.convention.applyPlugins
import com.yandey.kmplate.convention.libs
import com.yandey.kmplate.convention.model.CatalogAliases.Plugins
import com.yandey.kmplate.convention.model.CatalogAliases.Versions
import com.yandey.kmplate.convention.version
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jlleitschuh.gradle.ktlint.KtlintExtension

/** ktlint, configured by the root `.editorconfig`. `ktlintCheck` runs in `check`; `ktlintFormat` fixes. */
class KtlintConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        applyPlugins(Plugins.KTLINT)

        val buildDirectory = layout.buildDirectory.get().asFile
        extensions.configure<KtlintExtension> {
            version.set(libs.version(Versions.KTLINT))
            filter {
                // Generated sources (Compose resources, environment values, KSP) are not ours to format.
                exclude { it.file.startsWith(buildDirectory) }
            }
        }
    }
}