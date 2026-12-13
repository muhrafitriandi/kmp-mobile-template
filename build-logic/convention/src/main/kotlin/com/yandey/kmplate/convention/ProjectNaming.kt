package com.yandey.kmplate.convention

import com.yandey.kmplate.convention.model.CatalogAliases
import org.gradle.api.Project
import java.util.Locale

private const val PATH_SEPARATOR = ':'
private const val PACKAGE_SEPARATOR = '.'
private const val MODULE_WORD_SEPARATOR = '-'
private const val ENV_SCOPE_SEPARATOR = "_"
private val PATH_DELIMITERS = arrayOf(":", "-", "_")
private val CAMEL_CASE_BOUNDARY = Regex("([a-z0-9])([A-Z])")
private const val CAMEL_CASE_REPLACEMENT = "$1_$2"

/** `:core:network` → `com.yandey.kmplate.core.network`; a hyphen is a package separator too: `:core:designsystem-catalog` → `…core.designsystem.catalog`. */
internal fun Project.pathToPackageName(): String = libs.version(CatalogAliases.Versions.NAMESPACE) +
    path.replace(PATH_SEPARATOR, PACKAGE_SEPARATOR).replace(MODULE_WORD_SEPARATOR, PACKAGE_SEPARATOR).lowercase(Locale.ROOT)

/** `:core:network` → `CORE_NETWORK`, `:composeApp` → `COMPOSE_APP`: the module's scope in env keys. Full path, so two `data` modules never collide. */
internal fun Project.pathToEnvScope(): String = pathParts()
    .joinToString(ENV_SCOPE_SEPARATOR) { it.replace(CAMEL_CASE_BOUNDARY, CAMEL_CASE_REPLACEMENT) }
    .uppercase(Locale.ROOT)

/** `:composeApp` → `ComposeApp` */
internal fun Project.pathToFrameworkName(): String = pathParts().joinToString(separator = "") { part ->
    part.replaceFirstChar { it.titlecase(Locale.ROOT) }
}

private fun Project.pathParts(): List<String> = path.split(*PATH_DELIMITERS).filter { it.isNotEmpty() }