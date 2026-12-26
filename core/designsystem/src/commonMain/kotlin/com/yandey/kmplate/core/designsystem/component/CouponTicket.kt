package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.HorizontalAlignmentLine
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.MultiContentMeasurePolicy
import androidx.compose.ui.layout.VerticalAlignmentLine
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.takeOrElse
import com.yandey.kmplate.core.designsystem.generated.resources.Res
import com.yandey.kmplate.core.designsystem.generated.resources.common_copy
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.ShapeTokens
import com.yandey.kmplate.core.designsystem.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** Horizontal = the stub at the end, Vertical = the stub at the bottom. */
enum class TicketLayout { Horizontal, Vertical }

/** The line between the body and the stub. */
enum class Perforation { Dashed, Dotted, None }

/**
 * Color overrides for [CouponTicket]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property containerColor The container color.
 * @property stubColor The stub color.
 * @property contentColor The content color.
 */
@Immutable
data class CouponTicketColors(
    val containerColor: Color = Color.Unspecified,
    val stubColor: Color = Color.Unspecified,
    val contentColor: Color = Color.Unspecified,
)

/** Default values for [CouponTicket]. */
object CouponTicketDefaults {
    /** [CouponTicketColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    fun colors(
        containerColor: Color = Color.Unspecified,
        stubColor: Color = Color.Unspecified,
        contentColor: Color = Color.Unspecified,
    ): CouponTicketColors = CouponTicketColors(containerColor, stubColor, contentColor)
}

/** [base] with two round notches of [notchRadius] where the stub ([stubSize] from the end or the bottom) meets the body. */
internal data class TicketShape(
    private val base: Shape,
    private val notchRadius: Dp,
    private val stubSize: Dp,
    private val horizontal: Boolean,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val outline = Path().apply { addOutline(base.createOutline(size, layoutDirection, density)) }
        val radius = with(density) { notchRadius.toPx() }
        val stub = with(density) { stubSize.toPx() }
        val notches = Path().apply {
            if (horizontal) {
                val x = if (layoutDirection == LayoutDirection.Ltr) size.width - stub else stub
                addOval(Rect(Offset(x, 0f), radius))
                addOval(Rect(Offset(x, size.height), radius))
            } else {
                val y = size.height - stub
                addOval(Rect(Offset(0f, y), radius))
                addOval(Rect(Offset(size.width, y), radius))
            }
        }
        return Outline.Generic(Path.combine(PathOperation.Difference, outline, notches))
    }
}

private val DefaultNotchRadius = 10.dp
private val HorizontalStubWidth = 112.dp
private val VerticalStubHeight = 84.dp
private val PerforationWidth = 2.dp
private val DashLength = 6.dp
private val DashGap = 4.dp
private val DotGap = 6.dp
private val StubIconSize = 28.dp
private const val MAX_STUB_WIDTH_SCALE = 1.5f
private const val DOT_LENGTH = 0.1f
private const val PERFORATION_ALPHA = 0.45f
private const val SECONDARY_TEXT_ALPHA = 0.85f
private const val CODE_LETTER_SPACING = 0.12f

/**
 * A voucher or ticket: what it gives ([discount]), its [code] and when it ends, on a stub with cut-out notches.
 * [tone] picks the colors. With [showCopyAction] and a [code], a Copy button calls [onCopyCode]; copying to the
 * clipboard is the caller's job (`LocalClipboard`).
 */
@Composable
fun CouponTicket(
    title: String,
    discount: String,
    modifier: Modifier = Modifier,
    code: String? = null,
    expiry: String? = null,
    tone: StatusTone = StatusTone.Brand,
    layout: TicketLayout = TicketLayout.Horizontal,
    perforation: Perforation = Perforation.Dashed,
    showCopyAction: Boolean = true,
    onCopyCode: () -> Unit = {},
    colors: CouponTicketColors = CouponTicketDefaults.colors(),
    notchRadius: Dp = Dp.Unspecified,
    shape: Shape? = null,
) {
    val tones = tone.colors(MaterialTheme.colorScheme, AppTheme.extendedColors)
    val content = colors.contentColor.takeOrElse { tones.onContainer }
    val body = @Composable {
        Column(Modifier.background(colors.containerColor.takeOrElse { tones.container }).padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            Text(title, color = content.copy(alpha = SECONDARY_TEXT_ALPHA), style = MaterialTheme.typography.labelMedium)
            Text(discount, color = content, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            expiry?.let { Text(it, color = content.copy(alpha = SECONDARY_TEXT_ALPHA), style = MaterialTheme.typography.bodySmall) }
        }
    }
    val stub = @Composable {
        Column(
            Modifier.background(colors.stubColor.takeOrElse { tones.color }).padding(Spacing.S),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (code != null) {
                Text(code, color = tones.on, style = MaterialTheme.typography.titleSmall, letterSpacing = CODE_LETTER_SPACING.em, maxLines = 1)
                if (showCopyAction) {
                    BoxButton(
                        text = stringResource(Res.string.common_copy),
                        onClick = onCopyCode,
                        style = ButtonStyle.Text,
                        size = ComponentSize.ExtraSmall,
                        leadingIcon = AppIcons.ContentCopy,
                        colors = BoxButtonDefaults.colors(contentColor = tones.on),
                    )
                }
            } else {
                Icon(AppIcons.LocalOffer, contentDescription = null, modifier = Modifier.size(StubIconSize), tint = tones.on)
            }
        }
    }
    Layout(
        contents = listOf(body, stub, { Spacer(Modifier.perforation(perforation, content)) }),
        modifier = modifier.clipToTicket(shape ?: ShapeTokens.Large, notchRadius.takeOrElse { DefaultNotchRadius }),
        measurePolicy = if (layout == TicketLayout.Horizontal) SideBySideIfItFits else Stacked,
    )
}

/** Where the stub starts, for the notches: [StubStart] from the start edge when it is beside the body, [StubTop] from the top when it is below. */
private val StubStart = VerticalAlignmentLine(::minOf)
private val StubTop = HorizontalAlignmentLine(::minOf)

/** The outline of a ticket, with its notches where the layout put the stub. */
private fun Modifier.clipToTicket(base: Shape, notchRadius: Dp): Modifier = layout { measurable, constraints ->
    val ticket = measurable.measure(constraints)
    // Read here, not while placing: that places the body and the stub first, and they would stay where they were.
    val horizontal = ticket[StubStart] != AlignmentLine.Unspecified
    val stubSize = if (horizontal) ticket.width - ticket[StubStart] else ticket.height - ticket[StubTop]
    layout(ticket.width, ticket.height) {
        ticket.placeWithLayer(0, 0) {
            shape = TicketShape(base, notchRadius, stubSize.toDp(), horizontal)
            clip = true
        }
    }
}

/** The stub below the body, as high as its content needs. */
private val Stacked = MultiContentMeasurePolicy { measurables, constraints ->
    val (body, stub, line) = measurables.map { it.single() }
    stacked(body, stub, line, constraints)
}

/**
 * The stub beside the body. It grows with the user's text size, as far as the body has room to spare. When even the longest
 * word of the body doesn't fit beside it, with a long code or large text on a narrow screen, the stub goes below the body.
 */
private val SideBySideIfItFits = MultiContentMeasurePolicy { measurables, constraints ->
    val (body, stub, line) = measurables.map { it.single() }
    val needed = stub.maxIntrinsicWidth(Constraints.Infinity)
    val usual = maxOf(needed, HorizontalStubWidth.roundToPx())
    val largest = maxOf(needed, (HorizontalStubWidth * fontScale.coerceIn(1f, MAX_STUB_WIDTH_SCALE)).roundToPx())
    val bodyWidth = body.maxIntrinsicWidth(Constraints.Infinity)
    val total = if (constraints.hasBoundedWidth) constraints.maxWidth else bodyWidth + largest
    val room = total - body.minIntrinsicWidth(Constraints.Infinity)
    if (needed > room) {
        stacked(body, stub, line, constraints)
    } else {
        val stubWidth = (total - bodyWidth).coerceIn(usual, largest).coerceAtMost(room)
        sideBySide(body, stub, line, constraints, total, stubWidth)
    }
}

private fun MeasureScope.sideBySide(
    body: Measurable,
    stub: Measurable,
    line: Measurable,
    constraints: Constraints,
    width: Int,
    stubWidth: Int,
): MeasureResult {
    val start = width - stubWidth
    val height = constraints.constrainHeight(maxOf(body.minIntrinsicHeight(start), stub.minIntrinsicHeight(stubWidth)))
    val placedBody = body.measure(Constraints.fixed(start, height))
    val placedStub = stub.measure(Constraints.fixed(stubWidth, height))
    val placedLine = line.measure(Constraints.fixed(PerforationWidth.roundToPx(), height))
    return layout(width, height, mapOf(StubStart to start)) {
        placedBody.placeRelative(0, 0)
        placedStub.placeRelative(start, 0)
        placedLine.placeRelative(start, 0)
    }
}

private fun MeasureScope.stacked(
    body: Measurable,
    stub: Measurable,
    line: Measurable,
    constraints: Constraints,
): MeasureResult {
    val width = if (constraints.hasBoundedWidth) constraints.maxWidth else maxOf(body.maxIntrinsicWidth(Constraints.Infinity), stub.maxIntrinsicWidth(Constraints.Infinity))
    val placedBody = body.measure(Constraints(minWidth = width, maxWidth = width))
    val stubHeight = maxOf(VerticalStubHeight.roundToPx(), stub.minIntrinsicHeight(width))
    val placedStub = stub.measure(Constraints.fixed(width, stubHeight))
    val placedLine = line.measure(Constraints.fixed(width, PerforationWidth.roundToPx()))
    val top = placedBody.height
    return layout(width, constraints.constrainHeight(top + stubHeight), mapOf(StubTop to top)) {
        placedBody.placeRelative(0, 0)
        placedStub.placeRelative(0, top)
        placedLine.placeRelative(0, top)
    }
}

/** The line between the body and the stub, along the longer side of its own space. */
private fun Modifier.perforation(style: Perforation, color: Color): Modifier = if (style == Perforation.None) {
    this
} else {
    drawBehind {
        val width = size.minDimension
        val pattern = if (style == Perforation.Dashed) floatArrayOf(DashLength.toPx(), DashGap.toPx()) else floatArrayOf(DOT_LENGTH, DotGap.toPx())
        val upright = size.height > size.width
        drawLine(
            color.copy(alpha = PERFORATION_ALPHA),
            start = if (upright) Offset(width / 2, 0f) else Offset(0f, width / 2),
            end = if (upright) Offset(width / 2, size.height) else Offset(size.width, width / 2),
            strokeWidth = width,
            cap = if (style == Perforation.Dotted) StrokeCap.Round else StrokeCap.Butt,
            pathEffect = PathEffect.dashPathEffect(pattern),
        )
    }
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun CouponTicketTonesPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        listOf(StatusTone.Brand, StatusTone.Success, StatusTone.Warning).forEach { tone ->
            CouponTicket(title = "Early bird", discount = "20% off", code = "TRIP20", expiry = "Ends 30 June", tone = tone)
        }
    }
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun CouponTicketLayoutsPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        CouponTicket(title = "Free shipping", discount = "Rp 0 delivery", perforation = Perforation.Dotted)
        CouponTicket(title = "Weekend pass", discount = "\$15 off", code = "WKND15", layout = TicketLayout.Vertical, showCopyAction = false, perforation = Perforation.None)
    }
}