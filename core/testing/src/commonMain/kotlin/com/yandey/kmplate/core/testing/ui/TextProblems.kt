package com.yandey.kmplate.core.testing.ui

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextOverflow

/** Every text on the screen that has a [textProblem]. */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.textProblems(): List<String> = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
    .fetchSemanticsNodes(atLeastOneRootRequired = false)
    .mapNotNull { it.textProblem() }

/**
 * What is wrong with how this text is drawn, or null: a word broken in two ("Searc" and "h"), or lines that its place is too
 * low for. A last line that ends in "…" is fine here. Text inside `clearAndSetSemantics` can't be found, so check that by eye.
 */
internal fun SemanticsNode.textProblem(): String? {
    val layout = textLayout() ?: return null
    val text = layout.layoutInput.text.text
    // Not `didExceedMaxLines` or `isLineEllipsized`: on Android both miss a "…" in the middle of a line.
    val wholeLines = if (layout.layoutInput.overflow in ELLIPSES) layout.lineCount - 1 else layout.lineCount
    val brokenAt = (0 until wholeLines).map { layout.getLineEnd(it) }.firstOrNull { text.isInsideAWord(it) }
    return when {
        text.isBlank() -> null
        brokenAt != null -> """a word of "$text" is broken after "${text.take(brokenAt).takeLastWhile { it.isLetterOrDigit() }}""""
        !layout.multiParagraph.didExceedMaxLines && layout.isTooHigh() -> """"$text" is cut off: ${layout.size.height} of ${layout.multiParagraph.height} px high"""
        else -> null
    }
}

/** A line has some empty space above and below its letters, so losing a little of it cuts nothing off. */
private fun TextLayoutResult.isTooHigh(): Boolean = multiParagraph.height - size.height > multiParagraph.getLineHeight(0) * EMPTY_PART_OF_A_LINE

internal fun SemanticsNode.textLayout(): TextLayoutResult? {
    val results = mutableListOf<TextLayoutResult>()
    config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
    return results.firstOrNull()
}

/** A name from code, like `CORE_API_KEY`, isn't a word: it may be wider than any line, and it reads fine in two parts. */
private fun String.isInsideAWord(index: Int): Boolean {
    if (index !in 1 until length || !this[index - 1].isLetterOrDigit() || !this[index].isLetterOrDigit()) return false
    val name = take(index).takeLastWhile { it.isPartOfAName() } + drop(index).takeWhile { it.isPartOfAName() }
    return '_' !in name
}

private fun Char.isPartOfAName(): Boolean = isLetterOrDigit() || this == '_'

private val ELLIPSES = setOf(TextOverflow.Ellipsis, TextOverflow.StartEllipsis, TextOverflow.MiddleEllipsis)
private const val EMPTY_PART_OF_A_LINE = 0.1f