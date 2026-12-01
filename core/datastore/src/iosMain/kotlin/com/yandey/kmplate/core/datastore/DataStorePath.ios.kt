package com.yandey.kmplate.core.datastore

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

/** The file in the app's Documents directory (kept across updates). */
@OptIn(ExperimentalForeignApi::class)
fun dataStorePath(fileName: String): String {
    val url = NSFileManager.defaultManager.URLForDirectory(NSDocumentDirectory, NSUserDomainMask, null, true, null)
    return requireNotNull(url?.path) { "The Documents directory is not available" } + "/" + fileName
}