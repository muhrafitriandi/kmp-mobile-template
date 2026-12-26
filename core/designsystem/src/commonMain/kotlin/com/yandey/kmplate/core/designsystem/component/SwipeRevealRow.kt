package com.yandey.kmplate.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.takeOrElse
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.preview.PreviewRtl
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.Spacing
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/** The edge the actions sit on: End = swipe toward the start to reveal them, Start = swipe toward the end. */
enum class SwipeSide { Start, End }

/**
 * One action behind a SwipeRevealRow. [contentColor] defaults to the theme's "on" color for [containerColor].
 *
 * @property label The action's name, under its icon and read by screen readers.
 * @property icon The action's icon.
 * @property containerColor The action's background.
 * @property contentColor Its icon and label color; unspecified picks one that contrasts with [containerColor].
 */
@Immutable
data class SwipeAction(
    val label: String,
    val icon: Painter,
    val containerColor: Color,
    val contentColor: Color = Color.Unspecified,
)

/** Where a released row settles. */
internal enum class SwipeTarget { Closed, Open, Full }

/**
 * Past [fullThreshold] (a fraction of [rowWidth]) the first action runs; past half the actions it stays open; else it
 * closes. [offset] may be negative (either direction counts).
 */
internal fun swipeTarget(
    offset: Float,
    rowWidth: Float,
    actionsWidth: Float,
    fullThreshold: Float,
): SwipeTarget {
    val distance = abs(offset)
    return when {
        rowWidth > 0f && distance >= rowWidth * fullThreshold -> SwipeTarget.Full
        actionsWidth > 0f && distance >= actionsWidth / 2 -> SwipeTarget.Open
        else -> SwipeTarget.Closed
    }
}

private val DefaultActionWidth = 80.dp
private const val PERCENT = 100f
private const val MIN_FULL_SWIPE = 50
private const val MAX_FULL_SWIPE = 100

/**
 * A list row ([content]) that reveals [actions] when swiped, like archive or delete. Tapping an action, or swiping
 * past [fullSwipeThreshold] percent of the row (runs the first action), calls [onActionClick] with its index and
 * closes the row. Screen readers get the actions as custom actions on the row, so no swipe is needed.
 */
@Composable
fun SwipeRevealRow(
    actions: List<SwipeAction>,
    onActionClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    side: SwipeSide = SwipeSide.End,
    fullSwipeThreshold: Int = 80,
    actionWidth: Dp = Dp.Unspecified,
    shape: Shape? = null,
    content: @Composable () -> Unit,
) {
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var rowWidth by remember { mutableFloatStateOf(0f) }
    val width = actionWidth.takeOrElse { DefaultActionWidth }
    val actionsWidth = with(LocalDensity.current) { width.toPx() } * actions.size
    // Offsets are in layout direction: + moves the row toward the end. End-side actions need a move toward the start.
    val sign = if (side == SwipeSide.End) -1f else 1f
    val threshold = fullSwipeThreshold.coerceIn(MIN_FULL_SWIPE, MAX_FULL_SWIPE) / PERCENT
    val run: (Int) -> Unit = { index ->
        onActionClick(index)
        scope.launch { offset.animateTo(0f) }
    }
    val settle: () -> Unit = {
        scope.launch {
            when (swipeTarget(offset.value, rowWidth, actionsWidth, threshold)) {
                SwipeTarget.Full -> {
                    offset.animateTo(sign * rowWidth)
                    if (actions.isNotEmpty()) onActionClick(0)
                    offset.animateTo(0f)
                }

                SwipeTarget.Open -> offset.animateTo(sign * actionsWidth)

                SwipeTarget.Closed -> offset.animateTo(0f)
            }
        }
    }
    val dragState = rememberDraggableState { delta ->
        val range = if (sign < 0) -rowWidth..0f else 0f..rowWidth
        scope.launch { offset.snapTo((offset.value + delta).coerceIn(range)) }
    }
    SwipeRevealLayout(
        actions = actions,
        offset = { offset.value },
        rowWidth = { rowWidth },
        threshold = threshold,
        side = side,
        actionWidth = width,
        onActionClick = run,
        modifier = modifier.clip(shape ?: RectangleShape).onSizeChanged { rowWidth = it.width.toFloat() },
        contentModifier = Modifier.draggable(
            dragState,
            Orientation.Horizontal,
            enabled = actions.isNotEmpty(),
            reverseDirection = LocalLayoutDirection.current == LayoutDirection.Rtl,
            onDragStopped = { settle() },
        ),
        content = content,
    )
}

/** The row drawn at [offset]; separate from the drag state so previews can freeze a swipe. */
@Composable
private fun SwipeRevealLayout(
    actions: List<SwipeAction>,
    offset: () -> Float,
    rowWidth: () -> Float,
    threshold: Float,
    side: SwipeSide,
    actionWidth: Dp,
    onActionClick: (Int) -> Unit,
    modifier: Modifier,
    contentModifier: Modifier,
    content: @Composable () -> Unit,
) {
    val full = rowWidth() > 0f && abs(offset()) >= rowWidth() * threshold
    val labelSize = textSizeThatFits(actions.map { it.label }, MaterialTheme.typography.labelMedium) { widths -> widths.all { it <= actionWidth - Spacing.S * 2 } }
    Box(modifier) {
        if (offset() != 0f) {
            // Hidden from screen readers: the row's custom actions below are the accessible way in.
            Row(
                Modifier.matchParentSize().clearAndSetSemantics {},
                horizontalArrangement = if (side == SwipeSide.End) Arrangement.End else Arrangement.Start,
            ) {
                val shown = if (full) actions.take(1) else actions
                (if (side == SwipeSide.End) shown else shown.reversed()).forEach { action ->
                    val index = actions.indexOf(action)
                    ActionButton(action, labelSize, if (full) Modifier.weight(1f) else Modifier.width(actionWidth)) { onActionClick(index) }
                }
            }
        }
        Box(
            Modifier.fillMaxWidth()
                .offset { IntOffset(offset().roundToInt(), 0) }
                .background(MaterialTheme.colorScheme.surface)
                .semantics {
                    customActions = actions.mapIndexed { index, action ->
                        CustomAccessibilityAction(action.label) {
                            onActionClick(index)
                            true
                        }
                    }
                }
                .then(contentModifier),
        ) { content() }
    }
}

@Composable
private fun ActionButton(
    action: SwipeAction,
    labelSize: Float,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val content = action.contentColor.takeOrElse { contentColorFor(action.containerColor) }
    Column(
        modifier.fillMaxHeight().background(action.containerColor).clickable(onClick = onClick).padding(Spacing.S),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(action.icon, contentDescription = null, tint = content)
        LimitedTextSize(labelSize) {
            Text(action.label, color = content, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private val SampleActions
    @Composable get() = listOf(
        SwipeAction("Delete", AppIcons.Delete, MaterialTheme.colorScheme.error),
        SwipeAction("Archive", AppIcons.Inventory2, MaterialTheme.colorScheme.tertiary),
    )

@Composable
private fun SampleRow() = ListRow(headline = "Flight to Lisbon", supportingText = "Booking LX-2026 · 14 June", leadingContent = {
    Icon(AppIcons.FlightTakeoff, contentDescription = null)
})

@Preview(widthDp = 360)
@PreviewLightDark
@PreviewFontScale
@PreviewRtl
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun SwipeRevealRowStatesPreview() {
    // Frozen swipes: closed, actions revealed, past the full-swipe threshold, and revealed on the start side.
    val width = with(LocalDensity.current) { 360.dp.toPx() }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        listOf(0f to SwipeSide.End, -0.45f to SwipeSide.End, -0.85f to SwipeSide.End, 0.45f to SwipeSide.Start).forEach { (fraction, side) ->
            SwipeRevealLayout(SampleActions, { fraction * width }, { width }, 0.8f, side, DefaultActionWidth, {}, Modifier, Modifier) { SampleRow() }
        }
    }
}