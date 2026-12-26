package com.yandey.kmplate.di

import com.yandey.kmplate.core.common.storage.AppDirectories
import kotlinx.cinterop.ExperimentalForeignApi
import org.koin.core.annotation.Single
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathDirectory
import platform.Foundation.NSUserDomainMask

/** Documents (backed up, kept across updates) for the database and every store, Caches for what can be loaded again. */
@Single
fun appDirectories(): AppDirectories = AppDirectories(files = directory(NSDocumentDirectory), cache = directory(NSCachesDirectory))

@OptIn(ExperimentalForeignApi::class)
private fun directory(kind: NSSearchPathDirectory): String {
    val url = NSFileManager.defaultManager.URLForDirectory(kind, NSUserDomainMask, null, true, null)
    return requireNotNull(url?.path) { "Directory $kind is not available" }
}