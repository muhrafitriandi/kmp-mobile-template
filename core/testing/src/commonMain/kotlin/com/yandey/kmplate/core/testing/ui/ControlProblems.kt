package com.yandey.kmplate.core.testing.ui

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult

/** Every control on the screen that a user can't read or reach, and what the platform's accessibility checks find. */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.controlProblems(): List<String> {
    val accessibility = platformAccessibilityProblem()
    // The merged tree: what a screen reader finds, so not what a loading skeleton hides.
    val controls = onAllNodes(hasClickAction()).fetchSemanticsNodes(atLeastOneRootRequired = false).map { it.id }
    var cutOff = emptyList<String>()
    // Scrolling would run the accessibility checks again for every control.
    withoutPlatformAccessibilityChecks { cutOff = controls.mapNotNull { problemOf(it) } }
    return listOfNotNull(accessibility) + cutOff
}

@OptIn(ExperimentalTestApi::class)
private fun ComposeUiTest.problemOf(id: Int): String? {
    val nodes = nodesWithId(id)
    val scrollers = nodes.firstOrNull()?.ancestors()?.filter { SemanticsActions.ScrollBy in it.config }?.map { it.id }?.toList() ?: return null
    // performScrollTo only moves the closest scroller, so a row of tabs is then brought into view in the page around it.
    (listOf(id) + scrollers).dropLast(1).forEach { nodesWithId(it).onFirst().performScrollTo() }
    // A list may drop an item while it scrolls to another one.
    return nodes.firstOrNull()?.problem(scrolls = scrollers.isNotEmpty())
}

@OptIn(ExperimentalTestApi::class)
private fun ComposeUiTest.nodesWithId(id: Int) = onAllNodes(SemanticsMatcher("id $id") { it.id == id }, useUnmergedTree = true)

private fun SemanticsNodeInteractionCollection.firstOrNull(): SemanticsNode? = fetchSemanticsNodes(atLeastOneRootRequired = false).firstOrNull()

private fun SemanticsNode.ancestors(): Sequence<SemanticsNode> = generateSequence(parent) { it.parent }

private fun SemanticsNode.problem(scrolls: Boolean): String? {
    val shown = boundsInRoot
    return when {
        shown.isEmpty -> "${label()} can't be reached"
        shown.width < size.width - ROUNDING -> "${label()} is cut off: ${shown.width} of ${size.width} px wide"
        shown.height < size.height - ROUNDING && !scrolls -> "${label()} is cut off: ${shown.height} of ${size.height} px high"
        isLabelCutOff() -> "the text of ${label()} is cut off"
        else -> null
    }
}

/** Only for a control whose text is its name. A row or card shows content, which may end in "…". */
private fun SemanticsNode.isLabelCutOff(): Boolean = config.getOrNull(SemanticsProperties.Role) in ROLES_WITH_A_LABEL && family().any { it.textLayout()?.isCutOff() == true }

/** Not `hasVisualOverflow`: this layout is made again at the widest width allowed, so a short text always "overflows" its own. */
private fun TextLayoutResult.isCutOff(): Boolean =
    didOverflowHeight || (0 until lineCount).any { isLineEllipsized(it) || getLineRight(it) - getLineLeft(it) > size.width + ROUNDING }

private fun SemanticsNode.textLayout(): TextLayoutResult? {
    val results = mutableListOf<TextLayoutResult>()
    config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
    return results.firstOrNull()
}

private fun SemanticsNode.label(): String {
    val names = family().flatMap { node ->
        node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } + node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
    }
    return names.joinToString(" ", prefix = "\"", postfix = "\"").ifBlank { "a control without a name" }
}

private fun SemanticsNode.family(): Sequence<SemanticsNode> = sequence {
    yield(this@family)
    children.forEach { yieldAll(it.family()) }
}

private const val ROUNDING = 1.5f
private val ROLES_WITH_A_LABEL = setOf(Role.Button, Role.Tab, Role.Checkbox, Role.Switch, Role.RadioButton, Role.DropdownList)