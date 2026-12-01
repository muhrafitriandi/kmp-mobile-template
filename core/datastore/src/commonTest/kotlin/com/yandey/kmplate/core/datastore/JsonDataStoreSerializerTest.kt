package com.yandey.kmplate.core.datastore

import androidx.datastore.core.CorruptionException
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Result
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import okio.Buffer
import okio.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class JsonDataStoreSerializerTest {
    private suspend fun read(json: String): TestSettings = TestSettingsSerializer.readFrom(Buffer().writeUtf8(json))

    @Test
    fun writeThenRead_returnsTheSameValue_includingUnicode() = runTest {
        val settings = TestSettings(themeMode = "DARK 🌙 ß", launchCount = Int.MAX_VALUE)
        val buffer = Buffer()

        TestSettingsSerializer.writeTo(settings, buffer)

        assertEquals(settings, TestSettingsSerializer.readFrom(buffer))
    }

    @Test
    fun unknownAndMissingKeys_fallBackToDefaults_insteadOfFailing() = runTest {
        assertEquals(TestSettings(themeMode = "DARK"), read("""{"themeMode":"DARK","removedInV2":true}"""))
        assertEquals(TestSettings(), read("{}"))
    }

    @Test
    fun corruptContent_isACorruptionException() = runTest {
        listOf("", "{", "not json", """{"launchCount":"many"}""", "[]").forEach { content ->
            assertFailsWith<CorruptionException>("content=[$content]") { read(content) }
        }
    }

    @Test
    fun safeDataStoreCall_mapsIoFailures_andRethrowsCancellation() = runTest {
        assertEquals(Result.Success(1), safeDataStoreCall { 1 })
        assertEquals(Result.Failure(DataError.Local.DISK_FULL), safeDataStoreCall { throw IOException("write failed: ENOSPC (No space left on device)") })
        assertEquals(Result.Failure(DataError.Local.UNKNOWN), safeDataStoreCall { throw IOException("Permission denied") })
        assertFailsWith<CancellationException> { safeDataStoreCall { throw CancellationException() } }
    }
}