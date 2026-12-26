package com.yandey.kmplate.core.common.file

/**
 * A copy of a file the user picked, in the app's own cache (ADR 0038): every layer can pass it on and read it, with no
 * permission and nothing of the platform in it. Use it soon and don't store its [path]: the system may empty the cache,
 * and on iOS the app's directory moves with an update.
 *
 * @property path The absolute path.
 * @property name The name to show and to send, such as `holiday.jpg`.
 * @property mimeType Such as `image/jpeg`; `application/octet-stream` when the platform doesn't know it.
 * @property sizeBytes The size of the content.
 */
data class LocalFile(
    val path: String,
    val name: String,
    val mimeType: String,
    val sizeBytes: Long,
)