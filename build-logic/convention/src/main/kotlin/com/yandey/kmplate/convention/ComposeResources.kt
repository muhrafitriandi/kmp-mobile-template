package com.yandey.kmplate.convention

import com.yandey.kmplate.convention.model.ComposeResourcesConfig
import org.gradle.api.Project
import org.gradle.api.tasks.Sync
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.register
import org.jetbrains.compose.ComposeExtension
import org.jetbrains.compose.resources.ResourcesExtension

/**
 * Compose resources match a locale's language code as the platform reports it, and Android still reports some languages
 * by their old code before version 17 (Indonesian is `in` there, `id` on iOS). A module writes `values-id/` once; this serves the
 * module's `commonMain` resources from a synced copy that adds `values-in/` from it, so no module keeps two copies.
 */
internal fun Project.configureLegacyLocaleResources() {
    val source = layout.projectDirectory.dir(ComposeResourcesConfig.COMMON_MAIN_RESOURCES)
    val synced = tasks.register<Sync>(ComposeResourcesConfig.LEGACY_LOCALES_TASK) {
        description = "Copies commonMain's Compose resources and adds each legacy locale code's folder from its new code."
        from(source)
        ComposeResourcesConfig.LEGACY_LOCALE_CODES.forEach { (code, legacy) ->
            from(source.dir("${ComposeResourcesConfig.VALUES}-$code")) { into("${ComposeResourcesConfig.VALUES}-$legacy") }
        }
        into(layout.buildDirectory.dir(ComposeResourcesConfig.LEGACY_LOCALES_OUTPUT))
    }

    extensions.configure<ComposeExtension> {
        extensions.configure<ResourcesExtension> {
            // A provider of the task's output, so every resource task runs after the copy.
            customDirectory(ComposeResourcesConfig.COMMON_MAIN, synced.map { layout.projectDirectory.dir(it.destinationDir.absolutePath) })
        }
    }
}