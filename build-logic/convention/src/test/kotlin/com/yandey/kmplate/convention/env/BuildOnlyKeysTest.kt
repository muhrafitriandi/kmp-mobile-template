package com.yandey.kmplate.convention.env

import com.yandey.kmplate.convention.model.AppEnvironment
import com.yandey.kmplate.convention.model.ReleaseSigning
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BuildOnlyKeysTest {
    private val file = mapOf(
        "DEV_CORE_NETWORK_BASE_URL_STRING" to "https://example.com/",
        ReleaseSigning.KEYSTORE_PATH to "keys/upload.jks",
        ReleaseSigning.KEYSTORE_PASSWORD to "store-secret",
        ReleaseSigning.KEY_ALIAS to "upload",
        ReleaseSigning.KEY_PASSWORD to "key-secret",
    )

    @Test
    fun theSigningKeysNeverReachTheAppsValues() {
        assertEquals(mapOf("DEV_CORE_NETWORK_BASE_URL_STRING" to "https://example.com/"), file.withoutBuildOnlyKeys())
    }

    @Test
    fun aFileWithSigningKeysStillValidates() {
        val resolution = EnvironmentConfigResolver(setOf("CORE_NETWORK", "ANDROID_APP")).resolve(
            scope = "CORE_NETWORK",
            activeEnvironment = AppEnvironment.DEV,
            fileValues = file.withoutBuildOnlyKeys(),
            envVarValues = emptyMap(),
        )
        assertTrue(resolution.problems.isEmpty(), resolution.problems.toString())
        assertEquals(listOf("https://example.com/"), resolution.fields.map { it.value })
    }
}