package com.yandey.kmplate.architecture

import java.nio.ByteBuffer
import java.nio.ByteOrder

/** What is wrong with a notification sound, or null. iOS needs an uncompressed WAV of less than 30 seconds. */
internal fun problemWithSound(file: ByteArray): String? {
    val parts = wavParts(file) ?: return "is not a WAV file"
    val format = parts["fmt "]?.takeIf { it.remaining() >= FORMAT_BYTES }
    val data = parts["data"]
    val isPcm = format != null && format.getShort(format.position()).toInt() == PCM
    val bytesPerSecond = format?.getInt(format.position() + BYTES_PER_SECOND_AT) ?: 0
    return when {
        data == null || data.remaining() == 0 || bytesPerSecond <= 0 -> "has no sound in it"
        !isPcm -> "is not PCM"
        data.remaining() >= MAX_SECONDS * bytesPerSecond.toLong() -> "lasts $MAX_SECONDS seconds or more"
        else -> null
    }
}

/** The named parts after the 12 bytes `RIFF`, size, `WAVE`; null when those are missing. */
private fun wavParts(file: ByteArray): Map<String, ByteBuffer>? {
    if (file.size < HEADER_BYTES || file.text(0) != "RIFF" || file.text(FILE_TYPE_AT) != "WAVE") return null
    val parts = mutableMapOf<String, ByteBuffer>()
    var at = HEADER_BYTES
    while (at + PART_HEADER_BYTES <= file.size) {
        val start = at + PART_HEADER_BYTES
        val size = ByteBuffer.wrap(file).order(ByteOrder.LITTLE_ENDIAN).getInt(at + NAME_BYTES).coerceIn(0, file.size - start)
        parts[file.text(at)] = ByteBuffer.wrap(file, start, size).order(ByteOrder.LITTLE_ENDIAN)
        at = start + size + size % 2 // parts start at even places
    }
    return parts
}

private fun ByteArray.text(at: Int) = String(this, at, NAME_BYTES, Charsets.US_ASCII)

private const val NAME_BYTES = 4
private const val FILE_TYPE_AT = 8
private const val HEADER_BYTES = 12
private const val PART_HEADER_BYTES = 8
private const val FORMAT_BYTES = 16
private const val BYTES_PER_SECOND_AT = 8
private const val PCM = 1
private const val MAX_SECONDS = 30