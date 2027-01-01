package com.yandey.kmplate.core.datastore

import androidx.datastore.core.CorruptionException
import com.yandey.kmplate.core.testing.security.FakeDataCipher
import com.yandey.kmplate.core.testing.time.TestClock
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import kotlinx.coroutines.test.runTest
import okio.Buffer
import kotlin.test.Test
import kotlin.time.Duration.Companion.days

/** The format of a temporary file: the times in plain text, then the value. */
class TemporarySerializerTest {
    private val serializer = TemporarySerializer(TestSettingsSerializer)
    private val times = TemporaryLimits(1.days, 7.days).timesOf(TestClock.DEFAULT_INSTANT, TestClock.DEFAULT_INSTANT + 1.days)
    private val content = TemporaryContent(TestSettings(themeMode = "DARK"), times)

    @Test
    fun aValue_andItsTimes_areReadAsWritten() = runTest {
        val file = Buffer().also { serializer.writeTo(content, it) }

        file.copy().readUtf8Line() shouldBe "TMP1 1767225600000 1767312000000 1767398400000"
        serializer.readFrom(file) shouldBe content
    }

    @Test
    fun theTimesOfAnEncryptedFile_areReadWithoutItsKey() = runTest {
        val encrypted = TemporarySerializer(EncryptedSerializer(TestSettingsSerializer, EncryptedFile("draft.json", FakeDataCipher())))
        val file = Buffer().also { encrypted.writeTo(content, it) }

        file.copy().readUtf8() shouldNotContain "DARK"
        SavedTimes.readFrom(file.copy()) shouldBe times
        encrypted.readFrom(file) shouldBe content
    }

    @Test
    fun nothingStored_isAnEmptyFile() = runTest {
        val file = Buffer().also { serializer.writeTo(serializer.defaultValue, it) }

        file.size shouldBe 0
        serializer.readFrom(file) shouldBe serializer.defaultValue
    }

    @Test
    fun aFileWithoutWholeTimes_isCorrupt() = runTest {
        listOf("{}", "{}\n", "TMP1 1 2\n{}", "TMP1 1 2 3 4\n{}", "TMP1 1 2 x\n{}", "TMP2 1 2 3\n{}", "TMP1 1 2 3", "x".repeat(200) + "\n").forEach {
            withClue(it) { shouldThrow<CorruptionException> { serializer.readFrom(Buffer().writeUtf8(it)) } }
        }
    }
}