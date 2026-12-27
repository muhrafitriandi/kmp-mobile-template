package com.yandey.kmplate.core.platform.file

import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.getOrNull
import com.yandey.kmplate.core.common.storage.AppDirectories
import com.yandey.kmplate.core.testing.time.TestClock
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.io.Buffer
import kotlinx.io.IOException
import kotlinx.io.RawSource
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import kotlinx.io.readByteArray
import kotlinx.io.writeString
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.hours

private const val MB = 1024L * 1024

/** Real files in a temporary directory: what is copied, what is refused, and that nothing is left behind. */
class PickedCopiesTest {
    private val cache = Path(SystemTemporaryDirectory, "picked_copies_${Random.nextLong().toULong()}")
    private val clock = TestClock()
    private val copies = PickedCopies(AppDirectories(files = "$cache/files", cache = cache.toString()), clock)

    @AfterTest
    fun tearDown() = deleteAll(cache)

    private suspend fun add(
        source: RawSource,
        name: String = "ada.jpg",
        maxSizeBytes: Long = MB,
    ) = copies.add(source, name, "image/jpeg", maxSizeBytes)

    private suspend fun nameOf(name: String) = add(Buffer().apply { writeString("hello") }, name).getOrNull()?.name.orEmpty()

    private fun leftBehind() = Path(cache, "picked").let { if (SystemFileSystem.exists(it)) SystemFileSystem.list(it).toList() else emptyList() }

    @Test
    fun aFile_isCopiedWhole_withItsNameTypeAndSize() = runTest {
        val content = Random.nextBytes(300_000)

        val file = add(Buffer().apply { write(content) }).getOrNull().shouldNotBeNull()

        file.name shouldBe "ada.jpg"
        file.mimeType shouldBe "image/jpeg"
        file.sizeBytes shouldBe content.size.toLong()
        SystemFileSystem.source(Path(file.path)).buffered().use { it.readByteArray() }.contentEquals(content) shouldBe true
    }

    @Test
    fun aFileOfExactlyTheLimit_isKept_andOneByteMoreIsRefused() = runTest {
        add(EndlessSource(MB)).getOrNull()?.sizeBytes shouldBe MB
        leftBehind().size shouldBe 1

        add(EndlessSource(MB + 1)) shouldBe Result.Failure(PickedFileError.TooLarge(MB))
        leftBehind().size shouldBe 1
    }

    @Test
    fun aHugeFile_isRefused_withoutBeingReadToItsEnd() = runTest {
        val huge = EndlessSource(Long.MAX_VALUE)

        add(huge) shouldBe Result.Failure(PickedFileError.TooLarge(MB))

        (huge.sent < 2 * MB) shouldBe true
    }

    @Test
    fun deletingAll_leavesNoCopy_andIsFineWithoutAny() = runTest {
        copies.deleteAll() shouldBe Result.Success(Unit)
        add(EndlessSource(MB))

        copies.deleteAll() shouldBe Result.Success(Unit)

        leftBehind().shouldBeEmpty()
    }

    @Test
    fun anEmptyOrBrokenFile_isUnreadable_andLeavesNothing() = runTest {
        add(Buffer()) shouldBe Result.Failure(PickedFileError.Unreadable)
        add(BrokenSource()) shouldBe Result.Failure(PickedFileError.Unreadable)

        leftBehind().shouldBeEmpty()
    }

    @Test
    fun aCancelledCopy_leavesNothing() = runTest {
        val source = EndlessSource(Long.MAX_VALUE)
        lateinit var stop: () -> Unit
        source.afterEachRead = { if (source.sent > MB) stop() }
        val copying = launch { add(source, maxSizeBytes = Long.MAX_VALUE) }
        stop = { copying.cancel() }

        copying.join()

        copying.isCancelled shouldBe true
        leftBehind().shouldBeEmpty()
        copying.cancelAndJoin()
    }

    @Test
    fun twoFilesOfOneName_neverReplaceEachOther() = runTest {
        val first = add(Buffer().apply { writeString("first") }).getOrNull().shouldNotBeNull()
        val second = add(Buffer().apply { writeString("second") }).getOrNull().shouldNotBeNull()

        first.path shouldNotBe second.path
        second.name shouldBe first.name
    }

    @Test
    fun aCopyIsDeleted_whenItIsOlderThanADay() = runTest {
        val old = add(Buffer().apply { writeString("old") }).getOrNull().shouldNotBeNull()
        clock.advanceBy(23.hours)
        val recent = add(Buffer().apply { writeString("recent") }).getOrNull().shouldNotBeNull()
        clock.advanceBy(2.hours)

        add(Buffer().apply { writeString("new") })

        SystemFileSystem.exists(Path(old.path)) shouldBe false
        SystemFileSystem.exists(Path(recent.path)) shouldBe true
    }

    @Test
    fun aNameFromAnotherApp_isOnlyShown_andNeverPartOfThePath() = runTest {
        val file = add(Buffer().apply { writeString("hello") }, name = "../../50% #1?.jpg").getOrNull().shouldNotBeNull()

        file.name shouldBe "50% #1?.jpg"
        file.path.substringAfter("$cache/picked/").all { it.isLetterOrDigit() || it == '_' } shouldBe true
        nameOf("C:\\photos\\ada.jpg") shouldBe "ada.jpg"
        nameOf(" \n") shouldBe "file"
        nameOf("файл 📷.jpg") shouldBe "файл 📷.jpg"
        nameOf("a".repeat(500) + ".jpg").endsWith("a.jpg") shouldBe true
    }

    private fun deleteAll(path: Path) {
        if (SystemFileSystem.metadataOrNull(path)?.isDirectory == true) SystemFileSystem.list(path).forEach(::deleteAll)
        SystemFileSystem.delete(path, mustExist = false)
    }

    /** [size] zero bytes, never all in memory. */
    private class EndlessSource(private val size: Long) : RawSource {
        var sent = 0L
        var afterEachRead: () -> Unit = {}

        override fun readAtMostTo(sink: Buffer, byteCount: Long): Long {
            if (sent == size) return -1
            val count = minOf(byteCount, size - sent)
            sink.write(ByteArray(count.toInt()))
            sent += count
            afterEachRead()
            return count
        }

        override fun close() = Unit
    }

    private class BrokenSource : RawSource {
        override fun readAtMostTo(sink: Buffer, byteCount: Long): Long = throw IOException("The other app stopped")

        override fun close() = Unit
    }
}