package com.yandey.kmplate.core.common.validation

/** Characters that draw nothing yet aren't whitespace to `isBlank()`: zero-width space/joiners, word joiner, BOM, direction marks. */
private val INVISIBLE = setOf('\u200B', '\u200C', '\u200D', '\u2060', '\uFEFF', '\u200E', '\u200F')

/** True for text a user would see as empty: whitespace and invisible characters only. */
internal fun String.isBlankOrInvisible(): Boolean = all { it.isWhitespace() || it in INVISIBLE }