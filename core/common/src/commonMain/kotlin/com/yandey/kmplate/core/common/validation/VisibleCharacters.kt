package com.yandey.kmplate.core.common.validation

/**
 * How many characters a user sees: a flag, a family emoji and a letter with its accents are one each. The rules of Unicode's
 * extended grapheme clusters (UAX 29) that text in a form can meet, written here because `core:common` has no platform code and
 * the platforms' own breakers differ by version. shortcut: conjuncts of Indic scripts count per consonant, as before Unicode 15.1.
 */
internal fun String.visibleLength(): Int {
    var count = 0
    var previous: Int? = null
    var flagHalves = 0
    forEachCodePoint { current ->
        val before = previous
        val joins = before != null && (current.extends(before) || (current in FLAG_HALVES && flagHalves % 2 == 1))
        if (!joins) count++
        flagHalves = if (current in FLAG_HALVES) flagHalves + 1 else 0
        previous = current
    }
    return count
}

/** Counts code points: a surrogate pair is one, and a lone half counts too. */
internal fun String.codePointCount(): Int {
    var count = 0
    forEachCodePoint { count++ }
    return count
}

private inline fun String.forEachCodePoint(action: (Int) -> Unit) {
    var index = 0
    while (index < length) {
        val first = this[index++]
        if (first.isHighSurrogate() && index < length && this[index].isLowSurrogate()) {
            action(SUPPLEMENTARY_START + ((first - Char.MIN_HIGH_SURROGATE) shl SURROGATE_BITS) + (this[index++] - Char.MIN_LOW_SURROGATE))
        } else {
            action(first.code)
        }
    }
}

/** True when this code point is drawn as part of the character that ends with [previous]. */
private fun Int.extends(previous: Int): Boolean = when {
    this == LINE_FEED -> previous == CARRIAGE_RETURN
    isMark() || this in SKIN_TONES || this in TAGS -> previous != LINE_FEED && previous != CARRIAGE_RETURN
    previous == JOINER -> this >= FIRST_SYMBOL && toBmpChar()?.isLetter() != true
    this in HANGUL_FOLLOWING || this in HANGUL_FOLLOWING_EXTENDED -> previous.isHangul()
    this in HANGUL_LEADING || this in HANGUL_SYLLABLES -> previous in HANGUL_LEADING
    else -> false
}

private fun Int.isMark(): Boolean = this == JOINER || this == NON_JOINER || this in SPACING_VOWELS || toBmpChar()?.category in MARKS

private fun Int.toBmpChar(): Char? = if (this < SUPPLEMENTARY_START) toChar() else null

private fun Int.isHangul(): Boolean = this in HANGUL_LEADING || this in HANGUL_FOLLOWING || this in HANGUL_FOLLOWING_EXTENDED || this in HANGUL_SYLLABLES

private const val SUPPLEMENTARY_START = 0x10000
private const val SURROGATE_BITS = 10
private const val LINE_FEED = 0x0A
private const val CARRIAGE_RETURN = 0x0D
private const val NON_JOINER = 0x200C
private const val JOINER = 0x200D

/** After a joiner only a symbol continues the character ("👨‍👩‍👧"); a letter starts its own. */
private const val FIRST_SYMBOL = 0x2190

private val MARKS = setOf(CharCategory.NON_SPACING_MARK, CharCategory.ENCLOSING_MARK, CharCategory.COMBINING_SPACING_MARK)

/** Thai and Lao AM: letters by category, drawn with the consonant before them. */
private val SPACING_VOWELS = setOf(0x0E33, 0x0EB3)

/** Two make a flag. */
private val FLAG_HALVES = 0x1F1E6..0x1F1FF
private val SKIN_TONES = 0x1F3FB..0x1F3FF

/** Spell the region of a flag such as Scotland's. */
private val TAGS = 0xE0020..0xE007F
private val HANGUL_LEADING = 0x1100..0x115F
private val HANGUL_FOLLOWING = 0x1160..0x11FF
private val HANGUL_FOLLOWING_EXTENDED = 0xD7B0..0xD7FB
private val HANGUL_SYLLABLES = 0xAC00..0xD7A3