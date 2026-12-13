package com.yandey.kmplate.convention

import com.yandey.kmplate.convention.model.CatalogAliases.Plugins
import com.yandey.kmplate.convention.model.CatalogAliases.Versions
import com.yandey.kmplate.convention.model.DocumentationConfig
import com.yandey.kmplate.convention.model.ModuleKind
import com.yandey.kmplate.convention.model.QualityConfig
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.dokka.gradle.DokkaExtension

/**
 * Dokka in a library module: public API only (Dokka's default visibility), `.internal` packages suppressed, and source
 * links to this module's `src` on GitHub. `:documentation` aggregates every module into one site. In a shipped core
 * module Dokka reports each undocumented public declaration; Detekt's `detekt-core.yml` is what fails `check` on one
 * (ADR 0018). Dokka doesn't fail on warnings: an external package list it can't download is a warning too.
 */
internal fun Project.configureDokka() {
    applyPlugins(Plugins.DOKKA)
    val moduleDirectory = isolated.rootProject.projectDirectory.asFile.toPath().relativize(projectDir.toPath()).joinToString("/")
    val sourceUrl = listOf(libs.version(Versions.REPOSITORY_URL), "tree", DocumentationConfig.SOURCE_BRANCH, moduleDirectory, QualityConfig.SOURCE_ROOT).joinToString("/")

    val shippedCore = ModuleKind.of(path)?.isShippedCore == true
    extensions.configure<DokkaExtension> {
        dokkaSourceSets.configureEach {
            reportUndocumented.set(shippedCore)
            perPackageOption {
                matchingRegex.set(DocumentationConfig.INTERNAL_PACKAGES_REGEX)
                suppress.set(true)
            }
            sourceLink {
                localDirectory.set(layout.projectDirectory.dir(QualityConfig.SOURCE_ROOT))
                remoteUrl(sourceUrl)
                remoteLineSuffix.set(DocumentationConfig.SOURCE_LINE_SUFFIX)
            }
        }
    }
}