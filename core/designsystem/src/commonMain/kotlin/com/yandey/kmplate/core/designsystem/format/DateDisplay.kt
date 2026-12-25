package com.yandey.kmplate.core.designsystem.format

/**
 * How a date is written. Pick the first that fits:
 * - [Style]: the locale's own short, medium, long or full date. The default, and the only one a mapper formats.
 * - [Skeleton]: which parts to show; the locale picks their order, separators and names. For parts no style has
 *   ("Dec 2026", "Thu, Dec 3").
 * - [Pattern]: exactly this order and these separators in every language; only the names are translated. For a format a
 *   document or a partner prescribes: most languages would write the date differently.
 *
 * An app's own formats are named constants in one object, so a change reaches every screen:
 * `object DateFormats { val Month = DateDisplay.Skeleton("yMMMM") }`.
 */
sealed interface DateDisplay {
    /** The locale's date in one of its four lengths. In en-US: "12/3/26", "Dec 3, 2026", "December 3, 2026", "Thursday, December 3, 2026". */
    enum class Style : DateDisplay { SHORT, MEDIUM, LONG, FULL }

    /**
     * The parts to show, as pattern letters in any order: "yMMM" is "Dec 2026" in en-US and "2026年12月" in ja-JP.
     * Android only has it on a device, so format it where it is drawn, not in a mapper (its tests run on the JVM).
     *
     * @property fields the pattern letters of the parts: `y` year, `M` month, `d` day, `E` weekday, `Q` quarter.
     */
    data class Skeleton(val fields: String) : DateDisplay {
        init {
            requireLetters(fields, DATE_LETTERS)
        }
    }

    /**
     * An exact pattern: "dd MMM yyyy" is "03 Dec 2026" in en-US and "03 Des 2026" in id-ID. Text goes in single quotes.
     * Hours are written as given ("HH:mm"), whatever clock the user set.
     *
     * @property pattern the pattern letters in the order to write them.
     */
    data class Pattern(val pattern: String) : DateDisplay {
        init {
            requireLetters(pattern, DATE_LETTERS + TIME_LETTERS)
        }
    }

    private companion object {
        const val DATE_LETTERS = "yMLdEQ"
        const val TIME_LETTERS = "Hhmsa"
        val QUOTED = Regex("'[^']*'")

        // Letters both platforms read the same way. The most common mistake is among the others: YYYY is the year of the
        // week, so the last days of December show the next year.
        fun requireLetters(pattern: String, allowed: String) {
            val wrong = pattern.replace(QUOTED, "").firstOrNull { it.isAsciiLetter() && it !in allowed }
            require(pattern.isNotBlank() && wrong == null) {
                "\"$pattern\" is not a date format" + wrong?.let { ": the letter '$it' is not one of $allowed" }.orEmpty()
            }
        }

        fun Char.isAsciiLetter() = this in 'a'..'z' || this in 'A'..'Z'
    }
}