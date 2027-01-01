package com.yandey.kmplate.core.datastore

import kotlinx.cinterop.ExperimentalForeignApi
import okio.Path
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey

/** The mark is on the folder, so it has to exist. It covers everything in it. */
@OptIn(ExperimentalForeignApi::class)
internal actual fun keepOutOfBackups(folder: Path) {
    systemFileSystem.createDirectories(folder)
    NSURL.fileURLWithPath(folder.toString(), isDirectory = true).setResourceValue(true, forKey = NSURLIsExcludedFromBackupKey, error = null)
}