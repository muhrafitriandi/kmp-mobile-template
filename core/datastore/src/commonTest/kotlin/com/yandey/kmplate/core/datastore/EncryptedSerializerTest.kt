package com.yandey.kmplate.core.datastore

import androidx.datastore.core.CorruptionException
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.testing.security.FakeDataCipher
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import kotlinx.coroutines.test.runTest
import okio.Buffer
import okio.IOException
import kotlin.test.Test

class EncryptedSerializerTest {
    private val cipher = FakeDataCipher()
    private val dark = TestSettings(themeMode = "DARK", launchCount = 3)

    private fun serializer(name: String = "a.json", cipher: FakeDataCipher = this.cipher) = EncryptedSerializer(TestSettingsSerializer, EncryptedFile(name, cipher))

    private suspend fun fileOf(settings: TestSettings) = Buffer().also { serializer().writeTo(settings, it) }

    @Test
    fun aValue_isReadBack_andTheFileDoesNotShowIt() = runTest {
        val file = fileOf(dark)

        file.copy().readUtf8() shouldNotContain "DARK"
        serializer().readFrom(file) shouldBe dark
    }

    @Test
    fun aFileFromBeforeTheEncryption_isStillRead() = runTest {
        serializer().readFrom(Buffer().writeUtf8("""{"themeMode":"DARK","launchCount":3}""")) shouldBe dark
        shouldThrow<CorruptionException> { serializer().readFrom(Buffer()) } // an empty file is as corrupt as without encryption
    }

    @Test
    fun aLostKey_orAnotherStoresFile_isCorrupt_soTheStoreStartsOver() = runTest {
        shouldThrow<CorruptionException> { serializer(cipher = FakeDataCipher(key = 7)).readFrom(fileOf(dark)) }
        shouldThrow<CorruptionException> { serializer(name = "b.json").readFrom(fileOf(dark)) }
        shouldThrow<CorruptionException> { serializer().readFrom(Buffer().writeUtf8("ENC1")) }
    }

    @Test
    fun aKeyThatCannotBeReadRightNow_isAnIoFailure_soTheFileIsKept() = runTest {
        val file = fileOf(dark)
        cipher.failure = DataError.Local.UNKNOWN

        shouldThrow<IOException> { serializer().readFrom(file) }
        shouldThrow<IOException> { fileOf(dark) }
    }
}