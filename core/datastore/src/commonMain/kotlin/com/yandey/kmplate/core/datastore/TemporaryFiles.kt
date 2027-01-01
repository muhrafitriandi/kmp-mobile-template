package com.yandey.kmplate.core.datastore

import okio.Path

/** The files of temporary stores, whether a store opens them or not. The app calls [deleteExpired] once at every start. */
interface TemporaryFiles {
    /** Deletes the files that are over, also those of a store that a later version of the app no longer has. */
    suspend fun deleteExpired()
}

/** Leaves [folder] out of the phone's backups: a restored draft would be from another time. Android has a list for it (`backup_rules.xml`). */
internal expect fun keepOutOfBackups(folder: Path)