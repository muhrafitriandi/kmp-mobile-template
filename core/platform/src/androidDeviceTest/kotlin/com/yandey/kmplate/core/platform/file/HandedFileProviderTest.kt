package com.yandey.kmplate.core.platform.file

import android.provider.OpenableColumns
import androidx.test.platform.app.InstrumentationRegistry
import com.yandey.kmplate.core.common.file.LocalFile
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test

/** What another app gets to see of a file, through the system's own ContentResolver. */
class HandedFileProviderTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val downloaded = File(context.cacheDir, "downloads/1_a")

    @AfterTest
    fun tearDown() {
        downloaded.delete()
    }

    @Test
    fun theOtherApp_seesTheFilesNameTypeAndContent() {
        downloaded.parentFile?.mkdirs()
        downloaded.writeText("hello")
        val address = HandedFileProvider.addressOf(context, LocalFile(downloaded.path, "Báo cáo 7.pdf", "application/pdf", sizeBytes = 5))

        val resolver = context.contentResolver
        resolver.getType(address) shouldBe "application/pdf"
        resolver.query(address, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)!!.use {
            it.moveToFirst()
            it.getString(0) shouldBe "Báo cáo 7.pdf"
        }
        resolver.openInputStream(address)!!.use { it.readBytes().decodeToString() } shouldBe "hello"
    }

    @Test
    fun aFileOutsideTheSharedFolders_isNeverHandedOver() {
        val private = File(context.filesDir, "app.db").apply { writeText("private") }

        shouldThrow<IllegalArgumentException> { HandedFileProvider.addressOf(context, LocalFile(private.path, "app.db", "application/pdf", sizeBytes = 7)) }
        private.delete()
    }
}