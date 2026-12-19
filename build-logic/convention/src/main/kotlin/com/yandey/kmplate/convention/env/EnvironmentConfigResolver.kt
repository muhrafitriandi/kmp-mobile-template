package com.yandey.kmplate.convention.env

import com.yandey.kmplate.convention.model.AppEnvironment
import com.yandey.kmplate.convention.model.EnvValueType

/** Fields every `BuildKonfig` gets without a key, so no key may define them. */
object GeneratedFields {
    /** The active environment's key (`dev`, `qa`, `prod`), for display and crash reports, never for branching. */
    const val ENVIRONMENT = "ENVIRONMENT"
}

/** One generated `BuildKonfig` field. */
data class EnvField(
    val name: String,
    val type: EnvValueType,
    val value: String,
)

/** Either [fields] to generate, or every [problems] found. Never both. */
data class EnvResolution(
    val fields: List<EnvField>,
    val problems: List<String>,
)

/**
 * Picks the env keys that belong to one module and validates them. Pure logic, no Gradle types, so every rule is unit-tested.
 *
 * Keys: `<ENV>_<SCOPE>_<NAME>_<TYPE>` (one environment) or `<SCOPE>_<NAME>_<TYPE>` (global, same in every environment).
 * A key belongs to the longest matching module scope, so `:core:network` never picks up `:core:network:mock` keys.
 */
class EnvironmentConfigResolver(private val knownScopes: Set<String>) {
    fun resolve(
        scope: String,
        activeEnvironment: AppEnvironment,
        fileValues: Map<String, String>,
        envVarValues: Map<String, String>,
    ): EnvResolution {
        val problems = mutableListOf<String>()

        AppEnvironment.entries.firstOrNull { scope.startsWith(it.keyPrefix) }?.let {
            problems += "Module scope '$scope' starts with the reserved environment prefix '${it.keyPrefix}'. Rename the module."
        }
        fileValues.keys.filter { parse(it) == null }.forEach {
            problems += "'$it' does not start with a module scope. Expected <ENV>_<SCOPE>_<NAME>_<TYPE> or <SCOPE>_<NAME>_<TYPE>."
        }

        val ownKeys = (fileValues + envVarValues).mapNotNull { (key, value) ->
            parse(key)?.takeIf { it.scope == scope }?.let { it to value }
        }
        if (ownKeys.isEmpty()) {
            problems += "No keys for scope '$scope'. Add '<ENV>_${scope}_<NAME>_<TYPE>' or '${scope}_<NAME>_<TYPE>', or remove the buildkonfig plugin."
        }

        val entries = ownKeys.mapNotNull { (key, value) -> validate(key, value, problems) }
        entries.filter { it.name == GeneratedFields.ENVIRONMENT }.forEach {
            problems += "'${it.key.raw}': ${GeneratedFields.ENVIRONMENT} is generated from the active environment; use another name."
        }
        problems += consistencyProblems(scope, activeEnvironment, entries)

        if (problems.isNotEmpty()) return EnvResolution(fields = emptyList(), problems = problems)
        val fields = entries
            .filter { it.key.environment == null || it.key.environment == activeEnvironment }
            .map { EnvField(name = it.name, type = it.type, value = it.value) }
            .sortedBy { it.name }
        return EnvResolution(fields = fields, problems = emptyList())
    }

    /**
     * The module scopes that [keys] belong to: the modules an app's values come from. Only a full key (with a type suffix)
     * names a scope, because a build's environment holds other variables too: Xcode exports `DOCUMENTATION_FOLDER_PATH`,
     * which would otherwise claim the `:documentation` module. A malformed key of a module with env keys is still reported,
     * by that module's own check.
     */
    fun scopesOf(keys: Set<String>): Set<String> = keys.mapNotNull { key ->
        parse(key)?.takeIf { EnvValueType.ofKey(it.rest) != null }?.scope
    }.toSet()

    private fun parse(key: String): ParsedKey? {
        val environment = AppEnvironment.entries.firstOrNull { key.startsWith(it.keyPrefix) }
        val withoutEnvironment = environment?.let { key.removePrefix(it.keyPrefix) } ?: key
        val scope = knownScopes
            .filter { withoutEnvironment.startsWith(it + SEPARATOR) }
            .maxByOrNull { it.length }
            ?: return null
        return ParsedKey(raw = key, environment = environment, scope = scope, rest = withoutEnvironment.removePrefix(scope + SEPARATOR))
    }

    private fun validate(
        parsed: ParsedKey,
        value: String,
        problems: MutableList<String>,
    ): Entry? {
        val key = parsed.raw
        val type = EnvValueType.ofKey(parsed.rest)
        if (type == null) {
            problems += "'$key' has no type suffix. End it with one of: ${EnvValueType.suffixes}."
            return null
        }
        val name = parsed.rest.removeSuffix(type.suffix)
        if (!FIELD_NAME.matches(name)) {
            problems += "'$key': '$name' is not a valid field name (A-Z, 0-9, _; starts with a letter)."
            return null
        }
        // A bad value is reported here, but the key still counts as present for the consistency checks.
        when {
            value.isBlank() -> problems += "'$key' is blank. Every key needs a value; express 'off' explicitly, e.g. a _BOOLEAN set to false."
            !type.accepts(value) -> problems += "'$key' = '$value' is not a valid ${type.name}."
        }
        return Entry(key = parsed, name = name, type = type, value = value)
    }

    private fun consistencyProblems(
        scope: String,
        activeEnvironment: AppEnvironment,
        entries: List<Entry>,
    ): List<String> = entries.groupBy { it.name }.flatMap { (name, sameName) ->
        val (global, perEnvironment) = sameName.partition { it.key.environment == null }
        buildList {
            if (global.isNotEmpty() && perEnvironment.isNotEmpty()) {
                add("'$name' is both global (${global.keys()}) and environment-specific (${perEnvironment.keys()}). Keep one.")
            }
            sameName.groupBy { it.key.environment }.values.filter { it.size > 1 }.forEach {
                add("${it.keys()} all define the field '$name'. Keep one.")
            }
            if (sameName.map { it.type }.distinct().size > 1) {
                add("'$name' has different types: ${sameName.keys()}. Use the same type in every environment.")
            }
            if (perEnvironment.isNotEmpty() && perEnvironment.none { it.key.environment == activeEnvironment }) {
                val definedIn = perEnvironment.mapNotNull { it.key.environment }.distinct().sorted().joinToString { it.name }
                add("${activeEnvironment.name} is missing '${activeEnvironment.keyPrefix}${scope}_$name${perEnvironment.first().type.suffix}' (defined in $definedIn).")
            }
        }
    }

    private fun List<Entry>.keys(): String = joinToString { it.key.raw }

    private data class ParsedKey(
        val raw: String,
        val environment: AppEnvironment?,
        val scope: String,
        val rest: String,
    )

    private data class Entry(
        val key: ParsedKey,
        val name: String,
        val type: EnvValueType,
        val value: String,
    )

    private companion object {
        const val SEPARATOR = "_"
        val FIELD_NAME = Regex("[A-Z][A-Z0-9_]*")
    }
}