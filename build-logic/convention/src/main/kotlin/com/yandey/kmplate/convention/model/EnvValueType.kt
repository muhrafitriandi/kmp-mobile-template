package com.yandey.kmplate.convention.model

/**
 * The mandatory type suffix of every env key (`…_BASE_URL_STRING`). The suffix is removed from the field name.
 * There is no default type: a key without a known suffix fails the build.
 */
enum class EnvValueType(
    val suffix: String,
    private val isValid: (String) -> Boolean,
) {
    STRING(suffix = "_STRING", isValid = { true }),
    BOOLEAN(suffix = "_BOOLEAN", isValid = { it == true.toString() || it == false.toString() }),
    INT(suffix = "_INT", isValid = { it.toIntOrNull() != null }),
    LONG(suffix = "_LONG", isValid = { it.toLongOrNull() != null }),
    ;

    fun accepts(value: String): Boolean = isValid(value)

    companion object {
        fun ofKey(key: String): EnvValueType? = entries.firstOrNull { key.endsWith(it.suffix) }

        val suffixes: String get() = entries.joinToString { it.suffix }
    }
}

object EnvFiles {
    /** Local, git-ignored values. Environment variables with the same name win. */
    const val ENV_PROPERTIES = "env.properties"
}