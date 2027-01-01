package com.yandey.kmplate.core.testing.storage

import kotlinx.io.IOException
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray

/** Every file in [folder] and below, by its path. A folder that isn't there has none. */
fun filesIn(folder: String): List<String> {
    val path = Path(folder)
    val data = SystemFileSystem.metadataOrNull(path)
    return when {
        data == null -> emptyList()
        data.isDirectory -> childrenOf(path).flatMap { filesIn(it.toString()) }
        else -> listOf(path.toString())
    }
}

/** The system doesn't let the app look into each of its folders. */
private fun childrenOf(folder: Path): Collection<Path> = try {
    SystemFileSystem.list(folder)
} catch (_: IOException) {
    emptyList()
}

/** Whether [text] is anywhere in the bytes of the file at [path], as UTF-8. No file holds nothing. */
fun fileHolds(path: String, text: String): Boolean = try {
    // One character per byte, so a file that isn't text is searched too.
    val bytes = SystemFileSystem.source(Path(path)).buffered().use { it.readByteArray() }
    text.encodeToByteArray().asOneCharacterPerByte() in bytes.asOneCharacterPerByte()
} catch (_: IOException) {
    false
}

private fun ByteArray.asOneCharacterPerByte(): String = CharArray(size) { this[it].toUByte().toInt().toChar() }.concatToString()