package com.yandey.kmplate.convention.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ReleaseSigningTest {
    private val all = mapOf(
        ReleaseSigning.KEYSTORE_PATH to "/keys/upload.jks",
        ReleaseSigning.KEYSTORE_PASSWORD to "store-secret",
        ReleaseSigning.KEY_ALIAS to "upload",
        ReleaseSigning.KEY_PASSWORD to "key-secret",
    )

    @Test
    fun everyVariableSetSignsWithTheUploadKey() {
        assertEquals(
            ReleaseSigning.Key.Upload("/keys/upload.jks", "store-secret", "upload", "key-secret"),
            ReleaseSigning.key(all::get),
        )
    }

    @Test
    fun noVariableSetSignsWithTheDebugKey() {
        assertEquals(ReleaseSigning.Key.Debug, ReleaseSigning.key { null })
        assertEquals(ReleaseSigning.Key.Debug, ReleaseSigning.key { " " })
    }

    @Test
    fun someButNotAllFailsAndNamesWhatIsMissing() {
        all.keys.forEach { left ->
            val error = assertFailsWith<IllegalStateException>(left) { ReleaseSigning.key((all - left)::get) }
            assertTrue(left in error.message.orEmpty(), error.message)
        }
        val blank = all + (ReleaseSigning.KEY_PASSWORD to "")
        assertFailsWith<IllegalStateException> { ReleaseSigning.key(blank::get) }
    }

    @Test
    fun onlyProdShipsSoOnlyItsReleaseRefusesTheDebugKey() {
        assertEquals(listOf(AppEnvironment.PROD), AppEnvironment.entries.filter { it.releaseNeedsUploadKey })
    }

    @Test
    fun theRefusalNamesTheVariantAndEveryVariable() {
        val message = ReleaseSigning.debugKeyRefused("prodRelease")
        (listOf("prodRelease", "env.properties") + ReleaseSigning.VARIABLES).forEach { assertTrue(it in message, it) }
    }
}