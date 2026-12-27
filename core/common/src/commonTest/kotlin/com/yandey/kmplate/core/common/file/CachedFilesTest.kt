package com.yandey.kmplate.core.common.file

import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.getOrNull
import com.yandey.kmplate.core.common.storage.AppDirectories
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import kotlinx.io.readByteArray
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.time.Clock

/** Real files in a temporary directory. What a picked file adds to it is in `PickedCopiesTest`, a download in `FileDownloadsTest`. */
class CachedFilesTest {
    private val cache = Path(SystemTemporaryDirectory, "cached_files_${Random.nextLong().toULong()}")
    private val directories = AppDirectories(files = "$cache/files", cache = cache.toString())
    private val files = CachedFiles(directories, "reports", Clock.System)

    @AfterTest
    fun tearDown() = deleteTree(cache)

    private fun leftBehind() = Path(cache, "reports").let { if (SystemFileSystem.exists(it)) SystemFileSystem.list(it).size else 0 }

    /** Delivers [pieces] one after the other. */
    private suspend fun add(vararg pieces: ByteArray, maxSizeBytes: Long = 1024): Result<LocalFile, CachedFileError> {
        val waiting = pieces.toMutableList()
        return files.add("report.pdf", "application/pdf", maxSizeBytes) { into, _ ->
            val piece = waiting.removeFirstOrNull() ?: return@add -1
            into.write(piece)
            piece.size.toLong()
        }
    }

    @Test
    fun thePieces_becomeOneFile() = runTest {
        val file = add(byteArrayOf(1, 2), byteArrayOf(3)).getOrNull().shouldNotBeNull()

        file.copy(path = "") shouldBe LocalFile("", "report.pdf", "application/pdf", sizeBytes = 3)
        SystemFileSystem.source(Path(file.path)).buffered().use { it.readByteArray().toList() } shouldBe listOf<Byte>(1, 2, 3)
    }

    @Test
    fun aPieceWithoutBytes_isNotTheEnd() = runTest {
        // A channel answers 0 while it waits for more.
        add(byteArrayOf(), byteArrayOf(1)).getOrNull()?.sizeBytes shouldBe 1
    }

    @Test
    fun tooMuchOrNothing_isRefused_andLeavesNothing() = runTest {
        add(ByteArray(10), ByteArray(1), maxSizeBytes = 10) shouldBe Result.Failure(CachedFileError.TooLarge)
        add() shouldBe Result.Failure(CachedFileError.Empty)

        leftBehind() shouldBe 0
    }

    @Test
    fun whoeverDelivers_keepsItsOwnException_andNothingIsLeft() = runTest {
        shouldThrow<IOException> {
            files.add("report.pdf", "application/pdf", maxSizeBytes = 1024) { _, _ -> throw IOException("Connection reset") }
        }

        leftBehind() shouldBe 0
    }

    @Test
    fun aDeviceThatCannotStoreIt_isAnErrorOfItsOwn() = runTest {
        // A file where the folder should be.
        SystemFileSystem.createDirectories(cache)
        SystemFileSystem.sink(Path(cache, "reports")).close()

        add(byteArrayOf(1)).shouldBeInstanceOf<Result.Failure<CachedFileError>>().error.shouldBeInstanceOf<CachedFileError.Storage>()
    }

    @Test
    fun deletingAll_leavesNoFile_andNoOtherFolder() = runTest {
        files.deleteAll() shouldBe Result.Success(Unit)
        add(byteArrayOf(1))
        val other = Path(cache, "other").also { SystemFileSystem.sink(it).close() }

        files.deleteAll() shouldBe Result.Success(Unit)

        leftBehind() shouldBe 0
        SystemFileSystem.exists(other) shouldBe true
    }

    private fun deleteTree(path: Path) {
        if (SystemFileSystem.metadataOrNull(path)?.isDirectory == true) SystemFileSystem.list(path).forEach(::deleteTree)
        SystemFileSystem.delete(path, mustExist = false)
    }
}