package com.yandey.kmplate.core.testing.storage

import com.yandey.kmplate.core.common.storage.AppDirectories
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import kotlin.random.Random

@OptIn(ExperimentalForeignApi::class)
actual fun testAppDirectories(): AppDirectories {
    val path = NSTemporaryDirectory() + "test_files_${Random.nextLong().toULong()}"
    NSFileManager.defaultManager.createDirectoryAtPath(path, withIntermediateDirectories = true, attributes = null, error = null)
    return AppDirectories(files = path, cache = "$path/cache")
}