package com.yandey.kmplate.core.platform.file

import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.getOrNull
import com.yandey.kmplate.core.testing.coroutines.TestAppDispatchers
import com.yandey.kmplate.core.testing.storage.testAppDirectories
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import java.io.File
import kotlin.test.Test
import kotlin.time.Clock

/** The real `ContentResolver`, on files of the app itself. */
class PickedFilesTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun TestScope.files(): PickedFiles =
        PickedFilesImpl(context, PickedCopies(testAppDirectories(), Clock.System), TestAppDispatchers(StandardTestDispatcher(testScheduler)))

    @Test
    fun aReadableAddress_isKept() = runTest {
        val source = File(context.cacheDir, "source.txt").apply { writeText("hello") }

        val file = files().keep(PickedFile(Uri.fromFile(source).toString()), maxSizeBytes = 100).getOrNull().shouldNotBeNull()

        File(file.path).readText() shouldBe "hello"
        file.sizeBytes shouldBe 5
    }

    @Test
    fun anAddressNobodyKnows_isUnreadable() = runTest {
        files().keep(PickedFile("content://no.such.provider/1"), maxSizeBytes = 100) shouldBe Result.Failure(PickedFileError.Unreadable)
        files().keep(PickedFile("file:///no/such/file.jpg"), maxSizeBytes = 100) shouldBe Result.Failure(PickedFileError.Unreadable)
    }
}