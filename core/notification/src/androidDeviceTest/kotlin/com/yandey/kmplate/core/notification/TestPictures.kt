package com.yandey.kmplate.core.notification

import android.graphics.Bitmap
import android.media.ExifInterface
import com.yandey.kmplate.core.common.file.LocalFile
import java.io.ByteArrayOutputStream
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
        val jpeg = ByteArrayOutputStream().also { Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, QUALITY, it) }.toByteArray()
        // Written by hand: Android 8's ExifInterface adds no note to a picture without one.
        file.writeBytes(jpeg.copyOf(START_BYTES) + orientationNote(orientation) + jpeg.drop(START_BYTES))
        return file.toLocalFile()
    }

    fun broken(): LocalFile = file("broken").apply { writeText("not a picture") }.toLocalFile()

    fun missing(): LocalFile = file("missing").toLocalFile()

    fun delete() {
        folder.deleteRecursively()
    }

    /** The Exif part of a JPEG with one value in it: tag 0x0112, a short. */
    private fun orientationNote(orientation: Int): ByteArray =
        "ffe100224578696600004d4d002a0000000800010112000300000001${orientation.toString(radix = 16).padStart(4, '0')}000000000000".hexToByteArray()

    private fun file(name: String) = File(folder.apply { mkdirs() }, name)

    private fun File.toLocalFile() = LocalFile(path, name, "image/jpeg", length())

    private companion object {
        const val QUALITY = 90

        /** What every JPEG starts with, before its first part. */
        const val START_BYTES = 2
    }
}