package com.yandey.kmplate.convention.env

import com.yandey.kmplate.convention.model.AppEnvironment
import com.yandey.kmplate.convention.model.AppEnvironment.DEV
import com.yandey.kmplate.convention.model.AppEnvironment.PROD
import com.yandey.kmplate.convention.model.EnvValueType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EnvironmentConfigResolverTest {
    private val resolver = EnvironmentConfigResolver(knownScopes = setOf(NETWORK, NETWORK_MOCK, OTHER))

    private fun resolve(
        file: Map<String, String> = emptyMap(),
        envVars: Map<String, String> = emptyMap(),
        active: AppEnvironment = DEV,
        scope: String = NETWORK,
    ) = resolver.resolve(scope = scope, activeEnvironment = active, fileValues = file, envVarValues = envVars)

    private fun EnvResolution.assertProblem(fragment: String) {
        assertTrue(fields.isEmpty(), "fields must be empty when there are problems")
        assertTrue(problems.any { fragment in it }, "expected a problem containing '$fragment', got $problems")
    }

    @Test
    fun `picks only own keys of the active environment plus global keys, typed and sorted`() {
        val result = resolve(
            file = mapOf(
                "DEV_CORE_NETWORK_BASE_URL_STRING" to "https://dev/",
                "PROD_CORE_NETWORK_BASE_URL_STRING" to "https://prod/",
                "CORE_NETWORK_DB_VERSION_INT" to "1",
                "DEV_CORE_OTHER_SECRET_STRING" to "not mine",
            ),
        )

        assertEquals(emptyList(), result.problems)
        assertEquals(
            listOf(
                EnvField("BASE_URL", EnvValueType.STRING, "https://dev/"),
                EnvField("DB_VERSION", EnvValueType.INT, "1"),
            ),
            result.fields,
        )
    }

    @Test
    fun `a URL that is not https fails in any environment, not only the active one`() {
        val result = resolve(
            file = mapOf(
                "DEV_CORE_NETWORK_BASE_URL_STRING" to "https://dev/",
                "PROD_CORE_NETWORK_BASE_URL_STRING" to "http://prod/",
            ),
        )

        result.assertProblem("'PROD_CORE_NETWORK_BASE_URL_STRING' = 'http://prod/' must start with https://")
    }

    @Test
    fun `a field named URL or ending in _URL must be https, other strings may hold anything`() {
        listOf("CORE_NETWORK_URL_STRING", "CORE_NETWORK_AUTH_URL_STRING").forEach { key ->
            resolve(file = mapOf(key to "ws://host")).assertProblem("must start with https://")
        }
        val result = resolve(file = mapOf("CORE_NETWORK_URLS_SEEN_STRING" to "http://anything", "CORE_NETWORK_CLIENT_ID_STRING" to "http"))

        assertEquals(emptyList(), result.problems)
    }

    @Test
    fun `global key is present in every environment`() {
        val result = resolve(file = mapOf("CORE_NETWORK_DB_VERSION_INT" to "1"), active = PROD)

        assertEquals(listOf(EnvField("DB_VERSION", EnvValueType.INT, "1")), result.fields)
    }

    @Test
    fun `environment variable wins over env file for the same key`() {
        val result = resolve(
            file = mapOf("DEV_CORE_NETWORK_BASE_URL_STRING" to "https://file/"),
            envVars = mapOf("DEV_CORE_NETWORK_BASE_URL_STRING" to "https://env/"),
        )

        assertEquals("https://env/", result.fields.single().value)
    }

    @Test
    fun `nested module keys go to the longest matching scope`() {
        val result = resolve(
            file = mapOf(
                "DEV_CORE_NETWORK_BASE_URL_STRING" to "https://dev/",
                "DEV_CORE_NETWORK_MOCK_DELAY_INT" to "5",
            ),
        )

        assertEquals(listOf("BASE_URL"), result.fields.map { it.name })
    }

    @Test
    fun `missing type suffix fails`() {
        resolve(file = mapOf("DEV_CORE_NETWORK_BASE_URL" to "https://dev/")).assertProblem("has no type suffix")
    }

    @Test
    fun `old short suffix is not a type`() {
        resolve(file = mapOf("DEV_CORE_NETWORK_BASE_URL_STR" to "https://dev/")).assertProblem("has no type suffix")
    }

    @Test
    fun `blank value fails, from the file or from an environment variable`() {
        resolve(file = mapOf("DEV_CORE_NETWORK_BASE_URL_STRING" to "")).assertProblem("is blank")
        resolve(envVars = mapOf("DEV_CORE_NETWORK_BASE_URL_STRING" to "  ")).assertProblem("is blank")
    }

    @Test
    fun `blank key counts as present, so it is not also reported as missing`() {
        val result = resolve(
            file = mapOf(
                "DEV_CORE_NETWORK_BASE_URL_STRING" to "",
                "PROD_CORE_NETWORK_BASE_URL_STRING" to "https://prod/",
            ),
        )

        assertEquals(1, result.problems.size, result.problems.toString())
    }

    @Test
    fun `values that do not parse as their type fail`() {
        resolve(file = mapOf("CORE_NETWORK_RETRIES_INT" to "abc")).assertProblem("is not a valid INT")
        resolve(file = mapOf("CORE_NETWORK_RETRIES_INT" to "99999999999")).assertProblem("is not a valid INT")
        resolve(file = mapOf("CORE_NETWORK_TIMEOUT_LONG" to "1.5")).assertProblem("is not a valid LONG")
        resolve(file = mapOf("CORE_NETWORK_ENABLED_BOOLEAN" to "yes")).assertProblem("is not a valid BOOLEAN")
        resolve(file = mapOf("CORE_NETWORK_ENABLED_BOOLEAN" to "TRUE")).assertProblem("is not a valid BOOLEAN")
    }

    @Test
    fun `key defined for another environment but missing in the active one fails`() {
        resolve(
            file = mapOf(
                "QA_CORE_NETWORK_BASE_URL_STRING" to "https://qa/",
                "DEV_CORE_NETWORK_BASE_URL_STRING" to "https://dev/",
            ),
            active = PROD,
        ).assertProblem("PROD is missing 'PROD_CORE_NETWORK_BASE_URL_STRING' (defined in DEV, QA)")
    }

    @Test
    fun `same name with different types across environments fails`() {
        resolve(
            file = mapOf(
                "DEV_CORE_NETWORK_TIMEOUT_INT" to "1",
                "PROD_CORE_NETWORK_TIMEOUT_LONG" to "1",
            ),
        ).assertProblem("has different types")
    }

    @Test
    fun `same name both global and environment-specific fails`() {
        resolve(
            file = mapOf(
                "CORE_NETWORK_DB_VERSION_INT" to "1",
                "PROD_CORE_NETWORK_DB_VERSION_INT" to "2",
            ),
        ).assertProblem("is both global")
    }

    @Test
    fun `two keys that become the same field in one environment fail`() {
        resolve(
            file = mapOf(
                "DEV_CORE_NETWORK_X_STRING" to "a",
                "DEV_CORE_NETWORK_X_INT" to "1",
            ),
        ).assertProblem("all define the field 'X'")
    }

    @Test
    fun `invalid field name fails`() {
        resolve(file = mapOf("CORE_NETWORK_1ST_STRING" to "a")).assertProblem("is not a valid field name")
    }

    @Test
    fun `a key may not define the generated ENVIRONMENT field`() {
        resolve(file = mapOf("CORE_NETWORK_ENVIRONMENT_STRING" to "staging")).assertProblem("ENVIRONMENT is generated")
    }

    @Test
    fun `module with no keys fails`() {
        resolve(file = mapOf("DEV_CORE_OTHER_X_STRING" to "a")).assertProblem("No keys for scope 'CORE_NETWORK'")
    }

    @Test
    fun `env file key without a known module scope fails, so scope typos are caught`() {
        resolve(
            file = mapOf(
                "DEV_CORE_NETWORK_BASE_URL_STRING" to "https://dev/",
                "DEV_CORE_NETWROK_BASE_URL_STRING" to "https://typo/",
            ),
        ).assertProblem("'DEV_CORE_NETWROK_BASE_URL_STRING' does not start with a module scope")
    }

    @Test
    fun `unrelated environment variables are ignored`() {
        val result = resolve(
            file = mapOf("CORE_NETWORK_DB_VERSION_INT" to "1"),
            envVars = mapOf("PATH" to "/usr/bin"),
        )

        assertEquals(emptyList(), result.problems)
    }

    @Test
    fun `module scope starting with a reserved environment prefix fails`() {
        EnvironmentConfigResolver(knownScopes = setOf("DEV_TOOLS"))
            .resolve(scope = "DEV_TOOLS", activeEnvironment = DEV, fileValues = mapOf("DEV_TOOLS_X_STRING" to "a"), envVarValues = emptyMap())
            .assertProblem("reserved environment prefix")
    }

    @Test
    fun `all problems are reported together`() {
        val result = resolve(
            file = mapOf(
                "DEV_CORE_NETWORK_A" to "x",
                "DEV_CORE_NETWORK_B_INT" to "x",
                "DEV_CORE_NETWORK_C_STRING" to "",
            ),
        )

        assertEquals(3, result.problems.size, result.problems.toString())
    }

    private companion object {
        const val NETWORK = "CORE_NETWORK"
        const val NETWORK_MOCK = "CORE_NETWORK_MOCK"
        const val OTHER = "CORE_OTHER"
    }
}