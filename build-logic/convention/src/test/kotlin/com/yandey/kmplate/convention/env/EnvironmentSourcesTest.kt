package com.yandey.kmplate.convention.env

import com.yandey.kmplate.convention.model.EnvValueType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EnvironmentSourcesTest {
    @Test
    fun `names follow the scope and the field`() {
        assertEquals("CoreNetworkEnvironment", EnvironmentSources.accessorClassName("CORE_NETWORK"))
        assertEquals("FeatureOrdersDataEnvironment", EnvironmentSources.accessorClassName("FEATURE_ORDERS_DATA"))
        assertEquals("baseUrl", EnvironmentSources.propertyName("BASE_URL"))
        assertEquals("httpLogLevel", EnvironmentSources.propertyName("HTTP_LOG_LEVEL"))
        assertEquals("timeout2", EnvironmentSources.propertyName("TIMEOUT2"))
        assertEquals("CORE_NETWORK_BASE_URL", EnvironmentSources.runtimeKey("CORE_NETWORK", "BASE_URL"))
    }

    @Test
    fun `accessor has one typed property per field, sorted, read by its runtime key`() {
        val source = EnvironmentSources.accessorSource(
            packageName = "com.example.core.network",
            scope = "CORE_NETWORK",
            fields = listOf(
                EnvField(name = "TIMEOUT_MS", type = EnvValueType.LONG, value = ""),
                EnvField(name = "BASE_URL", type = EnvValueType.STRING, value = ""),
                EnvField(name = "RETRIES", type = EnvValueType.INT, value = ""),
                EnvField(name = "PINNING", type = EnvValueType.BOOLEAN, value = ""),
            ),
        )
        assertTrue("package com.example.core.network\n" in source)
        assertTrue("internal class CoreNetworkEnvironment(config: EnvironmentConfig) {" in source)
        val properties = source.lines().filter { it.trimStart().startsWith("val ") }.map { it.trim() }
        assertEquals(
            listOf(
                "val baseUrl: String = config.string(\"CORE_NETWORK_BASE_URL\")",
                "val pinning: Boolean = config.boolean(\"CORE_NETWORK_PINNING\")",
                "val retries: Int = config.int(\"CORE_NETWORK_RETRIES\")",
                "val timeoutMs: Long = config.long(\"CORE_NETWORK_TIMEOUT_MS\")",
            ),
            properties,
        )
    }

    @Test
    fun `values are sorted and escaped as Kotlin string literals`() {
        val source = EnvironmentSources.valuesSource(
            packageName = "com.example",
            propertyName = "buildEnvironment",
            environment = "qa",
            values = mapOf("B_KEY" to "a\"b\\c\$d\ne", "A_KEY" to "plain"),
        )
        assertTrue("internal val buildEnvironment: EnvironmentConfig = EnvironmentConfig(" in source)
        assertTrue("    name = \"qa\"," in source)
        val entries = source.lines().filter { " to " in it }.map { it.trim() }
        assertEquals(listOf("\"A_KEY\" to \"plain\",", "\"B_KEY\" to \"a\\\"b\\\\c\\\$d\\ne\","), entries)
    }

    @Test
    fun `no values gives an empty map`() {
        val source = EnvironmentSources.valuesSource(packageName = "com.example", propertyName = "testEnvironment", environment = "dev", values = emptyMap())
        assertTrue("internal val testEnvironment: EnvironmentConfig" in source)
        assertTrue("    values = emptyMap()," in source)
    }

    @Test
    fun `scopesOf keeps the longest matching module scope and drops keys without one`() {
        val resolver = EnvironmentConfigResolver(knownScopes = setOf("CORE_NETWORK", "CORE_NETWORK_MOCK", "CORE_OBSERVABILITY", "DOCUMENTATION"))
        val scopes = resolver.scopesOf(
            setOf(
                "DEV_CORE_NETWORK_BASE_URL_STRING",
                "QA_CORE_NETWORK_MOCK_DELAY_INT",
                "CORE_OBSERVABILITY_MIN_LOG_SEVERITY_STRING",
                "UNKNOWN_THING_STRING",
                // Exported by Xcode while it builds the framework: a module's scope, but no type suffix.
                "DOCUMENTATION_FOLDER_PATH",
            ),
        )
        assertEquals(setOf("CORE_NETWORK", "CORE_NETWORK_MOCK", "CORE_OBSERVABILITY"), scopes)
    }
}