package com.yandey.kmplate.core.notification

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import com.yandey.kmplate.core.common.file.LocalFile
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided
import java.io.File
import java.io.IOException
import java.util.UUID

/**
 * The pictures of scheduled notifications, one per notification, until it shows. They are copies, because a downloaded or
 * picked file is deleted after a day, and outside the cache, which the system may empty. Android leaves the folder out of
 * backups.
 */
@Factory
internal class NotificationPictures(
    @Provided private val context: Context,
    private val dispatchers: AppDispatchers,
) {
    private val folder by lazy { File(context.noBackupFilesDir, "notification_pictures") }

    /** Keeps a copy of [picture] for the notification [id], in place of the earlier one. Without a readable one, none is kept. */
    suspend fun keep(id: String, picture: LocalFile?) = withContext(dispatchers.io) {
        val copy = copyFor(id)
        try {
            if (picture == null) copy.delete() else File(picture.path).copyTo(copy, overwrite = true)
        } catch (_: IOException) {
            copy.delete() // gone, or the device is full: the texts matter more
        }
    }

    /** The kept picture of the notification [id], or null. */
    suspend fun kept(id: String): Bitmap? = withContext(dispatchers.io) { copyFor(id).decoded() }

    /** [picture] itself, or null when it can't be read. */
    suspend fun read(picture: LocalFile): Bitmap? = withContext(dispatchers.io) { File(picture.path).decoded() }

    suspend fun forget(id: String) = withContext(dispatchers.io) { copyFor(id).delete() }

    /** False when one is still there. */
    suspend fun forgetAll(): Boolean = withContext(dispatchers.io) { folder.deleteRecursively() }

    /** An id may hold any character, a file name may not. */
    private fun copyFor(id: String) = File(folder, UUID.nameUUIDFromBytes(id.encodeToByteArray()).toString())
}

/** Upright and at most [MAX_PIXELS] on its longer side: a camera's picture would fill the memory, and Android shows it small. */
private fun File.decoded(): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    val sampled = BitmapFactory.Options().apply { inSampleSize = (maxOf(bounds.outWidth, bounds.outHeight) / MAX_PIXELS).coerceAtLeast(1).takeHighestOneBit() }
    return BitmapFactory.decodeFile(path, sampled)?.let { bitmap ->
        val scale = (MAX_PIXELS.toFloat() / maxOf(bitmap.width, bitmap.height)).coerceAtMost(1f)
        // A strip thinner than a pixel can't be drawn.
        if (minOf(bitmap.width, bitmap.height) * scale < 1) return null
        val upright = Matrix().apply {
            postScale(scale, scale)
            postRotate(rotation())
        }
        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, upright, true)
    }
}

/** A camera stores a picture as its sensor saw it, and how to turn it beside it. */
private fun File.rotation(): Float = try {
    when (ExifInterface(path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
        ExifInterface.ORIENTATION_ROTATE_90 -> QUARTER_TURN
        ExifInterface.ORIENTATION_ROTATE_180 -> 2 * QUARTER_TURN
        ExifInterface.ORIENTATION_ROTATE_270 -> -QUARTER_TURN
        else -> 0f
    }
} catch (_: IOException) {
    0f // a format without such a note
}

private const val MAX_PIXELS = 1024
private const val QUARTER_TURN = 90f