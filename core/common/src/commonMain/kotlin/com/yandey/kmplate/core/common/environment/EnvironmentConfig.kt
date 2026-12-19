package com.yandey.kmplate.core.common.environment

/**
 * The values of the environment the app was built for (`dev`, `qa` or `prod`), handed to Koin once by the app at start-up
 * (ADR 0024). A module never reads a value by its key: it reads its generated `<Scope>Environment` class (for example
 * `CoreNetworkEnvironment(config).baseUrl`), one typed property per `<ENV>_<SCOPE>_<NAME>_<TYPE>` key in env.properties.
 *
 * @property name The environment's name, for display and crash reports. Never branch on it: give the module a key instead.
 */
class EnvironmentConfig(
    val name: String,
    private val values: Map<String, String>,
) {
    /** The value of [key]. A missing key is a build-logic bug, so it fails at start-up with the key named. */
    fun string(key: String): String = values[key] ?: error("The $name environment has no value for $key")

    /** The value of [key] as a Boolean (`true` or `false`; the build rejects anything else). */
    fun boolean(key: String): Boolean = string(key).toBooleanStrict()

    /** The value of [key] as an Int (the build rejects anything else). */
    fun int(key: String): Int = string(key).toInt()

    /** The value of [key] as a Long (the build rejects anything else). */
    fun long(key: String): Long = string(key).toLong()
}