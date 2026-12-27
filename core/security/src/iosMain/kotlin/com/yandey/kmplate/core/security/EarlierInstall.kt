package com.yandey.kmplate.core.security

import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.storage.AppDirectories
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager

/**
 * Removes the secrets of an earlier install, at the first launch after the user deleted the app and installed it again:
 * iOS deletes an app's files with it, but keeps its Keychain items. Without this, someone could find themselves signed in
 * to an account that was removed with the app, perhaps not even their own. Android removes both.
 *
 * `initKoin` calls it before anything else, because the first launch is recognized by [AppDirectories.files] being empty.
 * After an update that folder has the app's files, so nothing is removed, also not when the version before didn't call this.
 */
fun forgetEarlierInstall(directories: AppDirectories) = forgetEarlierInstall(directories.files, KeychainConfig.services)

@OptIn(ExperimentalForeignApi::class)
internal fun forgetEarlierInstall(filesFolder: String, services: List<String>) {
    val files = NSFileManager.defaultManager
    // Names can be read while the phone is still locked after a restart. A folder that can't be read counts as in use.
    val isFirstLaunch = files.contentsOfDirectoryAtPath(filesFolder, error = null)?.isEmpty() ?: false
    if (!isFirstLaunch) return
    val removed = services.map { SecureStoreImpl(it).removeAll() }
    // The app may leave this launch without a file of its own. When something couldn't be removed, the next launch tries again.
    if (removed.all { it is Result.Success }) files.createFileAtPath("$filesFolder/$MARKER", contents = null, attributes = null)
}

/** Says only that the app was opened before. */
private const val MARKER = ".opened"