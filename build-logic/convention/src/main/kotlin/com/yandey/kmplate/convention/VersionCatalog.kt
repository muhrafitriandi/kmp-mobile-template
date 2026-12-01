package com.yandey.kmplate.convention

import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.artifacts.ExternalModuleDependencyBundle
import org.gradle.api.artifacts.MinimalExternalModuleDependency
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.provider.Provider
import org.gradle.kotlin.dsl.getByType

private const val CATALOG_NAME = "libs"

internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named(CATALOG_NAME)

internal fun VersionCatalog.library(alias: String): Provider<MinimalExternalModuleDependency> = findLibrary(alias).orElseThrow { missingAlias("library", alias) }

internal fun VersionCatalog.bundle(alias: String): Provider<ExternalModuleDependencyBundle> = findBundle(alias).orElseThrow { missingAlias("bundle", alias) }

internal fun VersionCatalog.version(alias: String): String = findVersion(alias).orElseThrow { missingAlias("version", alias) }.requiredVersion

internal fun VersionCatalog.intVersion(alias: String): Int = version(alias).toInt()

internal fun VersionCatalog.pluginId(alias: String): String = findPlugin(alias).orElseThrow { missingAlias("plugin", alias) }.get().pluginId

/** Applies plugins by their version-catalog alias, so plugin ids live only in `libs.versions.toml`. */
internal fun Project.applyPlugins(vararg aliases: String) {
    aliases.forEach { pluginManager.apply(libs.pluginId(it)) }
}

private fun missingAlias(kind: String, alias: String) = GradleException("Version catalog '$CATALOG_NAME' has no $kind alias '$alias' (gradle/libs.versions.toml).")