package com.yandey.kmplate.core.common.storage

/**
 * Where the app keeps its files, decided once by the app (`:composeApp`, per platform): Android's private files
 * directory, iOS's Documents directory. Both are kept across updates and never cleared by the system. The storage modules
 * add their own file names with [file].
 *
 * @property files The absolute path of the app's files directory.
 */
public data class AppDirectories(val files: String) {
    /** The absolute path of file [name] in [files]. [name] is a plain file name, never a path. */
    public fun file(name: String): String {
        require(name.isNotBlank() && '/' !in name) { "A file name, not a path: [$name]" }
        return "$files/$name"
    }
}