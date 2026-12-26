package com.yandey.kmplate.core.common.storage

/**
 * Where the app keeps its files, decided once by the app (`:composeApp`, per platform). The storage modules add their own
 * file names with [file].
 *
 * @property files The absolute path for what must last: Android's private files directory, iOS's Documents directory. Kept
 * across updates and never cleared by the system.
 * @property cache The absolute path for what can be loaded again, such as images: each platform's caches directory. Never
 * backed up, and the system may empty it when the device runs out of space.
 */
data class AppDirectories(
    val files: String,
    val cache: String,
) {
    /** The absolute path of file [name] in [files]. [name] is a plain file name, never a path. */
    fun file(name: String): String {
        require(name.isNotBlank() && '/' !in name) { "A file name, not a path: [$name]" }
        return "$files/$name"
    }
}