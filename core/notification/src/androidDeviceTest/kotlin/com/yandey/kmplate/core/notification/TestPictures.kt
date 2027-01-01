package com.yandey.kmplate.core.notification

import android.graphics.Bitmap
import android.media.ExifInterface
import com.yandey.kmplate.core.common.file.LocalFile
import java.io.File

/** Real picture files in a folder of their own in [cache]. */
internal class TestPictures(cache: File) {
    private val folder = File(cache, "test_pictures")

    /** A JPEG. [orientation] is the note a camera leaves: how to turn what its sensor saw. */
    fun picture(
        width: Int,
        height: Int,
        orientation: Int = ExifInterface.ORIENTATION_NORMAL,
    ): LocalFile {
        val file = file("$width-$height-$orientation")
        file.outputStream().use { Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, QUALITY, it) }
        ExifInterface(file.path).apply { setAttribute(ExifInterface.TAG_ORIENTATION, orientation.toString()) }.saveAttributes()
        return file.toLocalFile()
    }

    fun broken(): LocalFile = file("broken").apply { writeText("not a picture") }.toLocalFile()

    fun missing(): LocalFile = file("missing").toLocalFile()

    fun delete() {
        folder.deleteRecursively()
    }

    private fun file(name: String) = File(folder.apply { mkdirs() }, name)

    private fun File.toLocalFile() = LocalFile(path, name, "image/jpeg", length())

    private companion object {
        const val QUALITY = 90
    }
}