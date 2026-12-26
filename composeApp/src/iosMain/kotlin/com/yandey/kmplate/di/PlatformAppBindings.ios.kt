package com.yandey.kmplate.di

import com.yandey.kmplate.core.common.storage.AppDirectories
import kotlinx.cinterop.ExperimentalForeignApi
import org.koin.core.annotation.Single
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

/** The one Documents-directory lookup (backed up, kept across updates): the database and every store live here. */
@Single
@OptIn(ExperimentalForeignApi::class)
fun appDirectories(): AppDirectories {
    val url = NSFileManager.defaultManager.URLForDirectory(NSDocumentDirectory, NSUserDomainMask, null, true, null)
    return AppDirectories(files = requireNotNull(url?.path) { "The Documents directory is not available" })
}