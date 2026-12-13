package com.yandey.kmplate.core.common.result

/**
 * The one disk-full rule of the local error boundaries (`safeDbCall`, `safeDataStoreCall`; kmp-error-handling, "The
 * boundary contract"). A full disk is the only local failure the user can fix, so it is the only one told apart: SQLite
 * says `SQLITE_FULL` / "database or disk is full", file I/O says "No space left on device" (ENOSPC). Anything else is
 * [DataError.Local.UNKNOWN].
 */
public fun localErrorFor(message: String?): DataError.Local =
    if (DISK_FULL_MESSAGES.any { message.orEmpty().contains(it, ignoreCase = true) }) DataError.Local.DISK_FULL else DataError.Local.UNKNOWN

private val DISK_FULL_MESSAGES = listOf("SQLITE_FULL", "disk is full", "No space left")