package com.yandey.kmplate.core.platform.file

import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.testing.time.TestClock
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.cinterop.BetaInteropApi
import kotlinx.coroutines.test.runTest
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import kotlinx.io.readString
import kotlinx.io.writeString
import platform.Foundation.NSString
import platform.Foundation.create
import platform.Foundation.precomposedStringWithCanonicalMapping
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.hours

@OptIn(BetaInteropApi::class)
class HandedFilesSimulatorTest {
    private val clock = TestClock()
    private val handed = HandedFiles(clock)
    private val cached = Path(SystemTemporaryDirectory, "1_${Random.nextLong().toULong()}")

    @AfterTest
    fun tearDown() = runTest {
        handed.clear()
        SystemFileSystem.delete(cached, mustExist = false)
    }

    private fun download(): LocalFile {
        SystemFileSystem.sink(cached).buffered().use { it.writeString("hello") }
        return LocalFile(cached.toString(), "Báo cáo 7.pdf", "application/pdf", sizeBytes = 5)
    }

    @Test
    fun theOtherApp_seesTheFilesNameAndContent_alsoWhenItIsHandedOverTwice() {
        val file = download()

        repeat(2) {
            val url = handed.add(file).shouldNotBeNull()

            // iOS writes "á" in an address as two characters, a letter and its accent: the same name to every app.
            NSString.create(string = url.lastPathComponent!!).precomposedStringWithCanonicalMapping shouldBe "Báo cáo 7.pdf"
            SystemFileSystem.source(Path(url.path!!)).buffered().use { it.readString() } shouldBe "hello"
        }
    }

    @Test
    fun aFile_staysForADay_forTheAppThatReadsIt() {
        val path = Path(handed.add(download()).shouldNotBeNull().path!!)

        clock.advanceBy(23.hours)
        handed.add(download())
        SystemFileSystem.exists(path) shouldBe true
        clock.advanceBy(2.hours)
        handed.add(download())

        SystemFileSystem.exists(path) shouldBe false
    }

    @Test
    fun removingTheUsersData_leavesNoFile_andIsFineWithoutAny() = runTest {
        val path = Path(handed.add(download()).shouldNotBeNull().path!!)

        handed.clear() shouldBe Result.Success(Unit)
        handed.clear() shouldBe Result.Success(Unit)

        SystemFileSystem.exists(path) shouldBe false
    }
}