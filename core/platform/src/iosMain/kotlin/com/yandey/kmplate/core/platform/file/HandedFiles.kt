package com.yandey.kmplate.core.platform.file

import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.storage.UserDataStore
import kotlinx.cinterop.ExperimentalForeignApi
import org.koin.core.annotation.Single
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUUID
import kotlin.time.Clock

/**
 * iOS shows another app a file under its name on the disk, and a file in the cache has none of its own (`CachedFiles`): each
 * one is handed over from a folder with a second name for the same content, which takes no room. The other app may read it
 * after this one has left the screen, so it stays for a day.
 */
@Single
@OptIn(ExperimentalForeignApi::class)
internal class HandedFiles(private val clock: Clock) : UserDataStore {
    private val files = NSFileManager.defaultManager
    private val root = NSTemporaryDirectory() + "handed"

    override val name = "handed files"

    /** Null when [file] is gone. */
    fun add(file: LocalFile): NSURL? {
        val now = clock.now().epochSeconds
        val folders = files.contentsOfDirectoryAtPath(root, error = null).orEmpty().filterIsInstance<String>()
        folders.filter { (it.substringBefore('_').toLongOrNull() ?: 0) < now - KEPT_SECONDS }.forEach { files.removeItemAtPath("$root/$it", error = null) }
        val folder = "$root/${now}_${NSUUID().UUIDString}"
        val path = "$folder/${file.name}"
        files.createDirectoryAtPath(folder, withIntermediateDirectories = true, attributes = null, error = null)
        return if (files.linkItemAtPath(file.path, toPath = path, error = null)) NSURL.fileURLWithPath(path) else null
    }

    override suspend fun clear(): EmptyResult<DataError.Local> {
        val isEmpty = !files.fileExistsAtPath(root) || files.removeItemAtPath(root, error = null)
        return if (isEmpty) Result.Success(Unit) else Result.Failure(DataError.Local.UNKNOWN)
    }

    private companion object {
        const val KEPT_SECONDS = 24L * 60 * 60
    }
}