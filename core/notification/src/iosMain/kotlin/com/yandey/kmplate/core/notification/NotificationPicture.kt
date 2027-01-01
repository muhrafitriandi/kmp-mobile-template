package com.yandey.kmplate.core.notification

import com.yandey.kmplate.core.common.file.LocalFile
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUUID
import platform.UniformTypeIdentifiers.UTType
import platform.UserNotifications.UNNotificationAttachment

/**
 * Gives [use] a copy of this picture to attach, or null when iOS can't show it: gone, larger than 10 MB, or not a JPEG, PNG
 * or GIF. iOS moves an attached file into a store of its own, so it never gets the app's own file, and what it didn't take is
 * deleted.
 */
@OptIn(ExperimentalForeignApi::class)
internal suspend fun <T> LocalFile.attached(use: suspend (UNNotificationAttachment?) -> T): T {
    val files = NSFileManager.defaultManager
    // iOS tells the format by the name, and a file in the cache has none (CachedFiles).
    val extension = UTType.typeWithMIMEType(mimeType)?.preferredFilenameExtension.orEmpty()
    val copy = "${NSTemporaryDirectory()}${NSUUID().UUIDString}.$extension"
    return try {
        files.copyItemAtPath(path, toPath = copy, error = null)
        use(UNNotificationAttachment.attachmentWithIdentifier("", NSURL.fileURLWithPath(copy), options = null, error = null))
    } finally {
        files.removeItemAtPath(copy, error = null)
    }
}