package com.yandey.kmplate.core.designsystem.component

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

/**
 * A national number mask: `#` is a digit, anything else is a separator shown once the digits reach it
 * (`(###) ###-####` + "41555" → "(415) 55"). Digits past the mask are appended. Same rule as the spec's `formatPhone`.
 */
internal class PhoneMask(private val mask: String) : VisualTransformation {
    /** How many digits the mask holds. */
    val digitCount: Int = mask.count { it == DIGIT }

    fun format(digits: String): String = layout(digits).text

    override fun filter(text: AnnotatedString): TransformedText {
        val laid = layout(text.text)
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int = laid.digitPositions.getOrElse(offset) { laid.text.length }

            override fun transformedToOriginal(offset: Int): Int = laid.digitPositions.count { it < offset }.coerceAtMost(text.length)
        }
        return TransformedText(AnnotatedString(laid.text), mapping)
    }

    /** The formatted text and, for each digit, its index in it. */
    private fun layout(digits: String): Laid {
        val out = StringBuilder()
        val positions = ArrayList<Int>(digits.length)
        var next = 0
        for (ch in mask) {
            if (next >= digits.length) break
            if (ch == DIGIT) {
                positions += out.length
                out.append(digits[next++])
            } else {
                out.append(ch)
            }
        }
        while (next < digits.length) {
            positions += out.length
            out.append(digits[next++])
        }
        return Laid(out.toString(), positions)
    }

    private class Laid(
        val text: String,
        val digitPositions: List<Int>,
    )

    private companion object {
        const val DIGIT = '#'
    }
}