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
 * Gives [use] a copy of this picture to attach, or null when it is gone or of a type iOS doesn't show. Broken content, or more
 * than 10 MB, iOS may refuse only when the notification is added. iOS moves an attached file into a store of its own, so it
 * never gets the app's own file, and what it didn't take is deleted.
 */
@OptIn(ExperimentalForeignApi::class)
internal suspend fun <T> LocalFile.attached(use: suspend (UNNotificationAttachment?) -> T): T {
    val files = NSFileManager.defaultManager
    // iOS tells the format by the name, and a file in the cache has none (CachedFiles).
    val extension = UTType.typeWithMIMEType(mimeType)?.preferredFilenameExtension.orEmpty()
    val copy = "${NSTemporaryDirectory()}${NSUUID().UUIDString}.$extension"
    return try {
        // iOS attaches a missing file without a word.
        val isCopied = files.copyItemAtPath(path, toPath = copy, error = null)
        use(if (isCopied) UNNotificationAttachment.attachmentWithIdentifier("", NSURL.fileURLWithPath(copy), options = null, error = null) else null)
    } finally {
        files.removeItemAtPath(copy, error = null)
    }
}