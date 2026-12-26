package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.yandey.kmplate.core.designsystem.generated.resources.Res
import com.yandey.kmplate.core.designsystem.generated.resources.common_receipt_discount
import com.yandey.kmplate.core.designsystem.generated.resources.common_receipt_service_fee
import com.yandey.kmplate.core.designsystem.generated.resources.common_receipt_subtotal
import com.yandey.kmplate.core.designsystem.generated.resources.common_receipt_tax
import com.yandey.kmplate.core.designsystem.generated.resources.common_receipt_total
import com.yandey.kmplate.core.designsystem.money.Currency
import com.yandey.kmplate.core.designsystem.money.MoneyConfig
import com.yandey.kmplate.core.designsystem.money.MoneyFormat
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** Comfortable = the spec's row spacing; Compact = tighter rows for long receipts. */
enum class ReceiptDensity { Comfortable, Compact }

/**
 * One item of a ReceiptSummary: [amount] in minor units of the receipt's currency.
 *
 * @property label What the amount is for, e.g. "Delivery".
 * @property amount The amount in minor units (cents).
 */
@Immutable
data class ReceiptLine(
    val label: String,
    val amount: Long,
)

/**
 * Color overrides for [ReceiptSummary]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property discountColor The discount color.
 * @property totalColor The total color.
 */
@Immutable
data class ReceiptSummaryColors(
    val discountColor: Color = Color.Unspecified,
    val totalColor: Color = Color.Unspecified,
)

/** Default values for [ReceiptSummary]. */
object ReceiptSummaryDefaults {
    /** [ReceiptSummaryColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    fun colors(discountColor: Color = Color.Unspecified, totalColor: Color = Color.Unspecified): ReceiptSummaryColors = ReceiptSummaryColors(discountColor, totalColor)
}

/** The extra rows a receipt can show, in minor units; null = not shown. [discount] is the amount taken off (positive). */
internal data class ReceiptExtras(
    val discount: Long?,
    val serviceFee: Long?,
    val tax: Long?,
)

/** Subtotal minus the discount plus the fee and tax that are shown. The component does no percent math: amounts come in ready. */
internal fun receiptTotal(subtotal: Long, extras: ReceiptExtras): Long = subtotal - (extras.discount ?: 0) + (extras.serviceFee ?: 0) + (extras.tax ?: 0)

private val ComfortableRowPadding = 8.dp
private val CompactRowPadding = 4.dp
private val SeparatorSpacing = 6.dp
private val LeaderHeight = 2.dp
private val LeaderGap = 4.dp
private const val LEADER_DOT = 0.1f
private const val LEADER_ALPHA = 0.5f

/**
 * The price breakdown before paying: [lines], then the subtotal, a discount, a service fee and tax (each shown when its
 * switch is on and its amount is given), and the total. Amounts are Long minor units formatted by MoneyFormat in [currency].
 */
@Composable
fun ReceiptSummary(
    lines: List<ReceiptLine>,
    modifier: Modifier = Modifier,
    currency: Currency = Currency.USD,
    showDiscount: Boolean = false,
    discount: Long? = null,
    showServiceFee: Boolean = false,
    serviceFee: Long? = null,
    showTax: Boolean = false,
    tax: Long? = null,
    leaderDots: Boolean = false,
    density: ReceiptDensity = ReceiptDensity.Comfortable,
    emphasizeTotal: Boolean = true,
    colors: ReceiptSummaryColors = ReceiptSummaryDefaults.colors(),
    totalStyle: TextStyle? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val config = remember(currency) { MoneyConfig.of(currency) }
    val extras = ReceiptExtras(discount?.takeIf { showDiscount }, serviceFee?.takeIf { showServiceFee }, tax?.takeIf { showTax })
    val subtotal = lines.sumOf { it.amount }
    val padding = if (density == ReceiptDensity.Compact) CompactRowPadding else ComfortableRowPadding
    val row: @Composable (String, Long, Color, TextStyle) -> Unit = { label, amount, color, style ->
        ReceiptRow(label, MoneyFormat.format(amount, config), color, style, leaderDots, padding)
    }
    Column(modifier.fillMaxWidth()) {
        lines.forEach { row(it.label, it.amount, scheme.onSurface, typography.bodyMedium) }
        Separator(Modifier.padding(vertical = SeparatorSpacing))
        row(stringResource(Res.string.common_receipt_subtotal), subtotal, scheme.onSurfaceVariant, typography.bodyMedium)
        extras.discount?.let {
            // shortcut: fixed labels ("Discount", "Tax") without the code or rate; add label parameters when a screen needs them.
            row(stringResource(Res.string.common_receipt_discount), -it, colors.discountColor.takeOrElse { AppTheme.extendedColors.success }, typography.bodyMedium)
        }
        extras.serviceFee?.let { row(stringResource(Res.string.common_receipt_service_fee), it, scheme.onSurfaceVariant, typography.bodyMedium) }
        extras.tax?.let { row(stringResource(Res.string.common_receipt_tax), it, scheme.onSurfaceVariant, typography.bodyMedium) }
        Separator(Modifier.padding(vertical = SeparatorSpacing))
        row(
            stringResource(Res.string.common_receipt_total),
            receiptTotal(subtotal, extras),
            colors.totalColor.takeOrElse { scheme.onSurface },
            totalStyle ?: if (emphasizeTotal) typography.titleLarge else typography.bodyLarge,
        )
    }
}

@Composable
private fun ReceiptRow(
    label: String,
    amount: String,
    color: Color,
    style: TextStyle,
    leaderDots: Boolean,
    verticalPadding: Dp,
) {
    Row(Modifier.fillMaxWidth().padding(vertical = verticalPadding), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
        var lastLine by remember { mutableStateOf<LastLine?>(null) }
        Text(
            label,
            Modifier.weight(1f).drawBehind { if (leaderDots) lastLine?.let { leaderDots(color, it) } },
            color = color,
            style = style,
            onTextLayout = { layout -> lastLine = layout.lastLine() },
        )
        Text(amount, color = color, style = style.copy(fontFeatureSettings = "tnum"))
    }
}

/** Where the last line of a label is: its edges and its baseline, in pixels. */
private data class LastLine(
    val left: Float,
    val right: Float,
    val baseline: Float,
)

private fun TextLayoutResult.lastLine(): LastLine = (lineCount - 1).let { LastLine(getLineLeft(it), getLineRight(it), getLineBaseline(it)) }

/** Dots from the end of the label to the amount, on the label's baseline. */
private fun DrawScope.leaderDots(color: Color, label: LastLine) {
    val gap = Spacing.Xs.toPx()
    val ltr = layoutDirection == LayoutDirection.Ltr
    val start = if (ltr) label.right + gap else label.left - gap
    val end = if (ltr) size.width else 0f
    if (if (ltr) start >= end else start <= end) return
    val y = label.baseline - LeaderHeight.toPx() / 2
    drawLine(
        color.copy(alpha = LEADER_ALPHA),
        Offset(start, y),
        Offset(end, y),
        strokeWidth = LeaderHeight.toPx(),
        cap = StrokeCap.Round,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(LEADER_DOT, LeaderGap.toPx())),
    )
}

private val SampleLines = listOf(
    ReceiptLine("Glacier hike × 2", 9_600),
    ReceiptLine("Gear rental", 2_450),
    ReceiptLine("Lunch box", 1_200),
)

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun ReceiptSummaryFullPreview() {
    ReceiptSummary(
        lines = SampleLines,
        modifier = Modifier.padding(Spacing.L),
        showDiscount = true,
        discount = 1_325,
        showServiceFee = true,
        serviceFee = 250,
        showTax = true,
        tax = 1_312,
    )
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun ReceiptSummaryCompactLeadersPreview() {
    ReceiptSummary(
        lines = SampleLines.map { it.copy(amount = it.amount * 160) },
        modifier = Modifier.padding(Spacing.L),
        currency = Currency.IDR,
        leaderDots = true,
        density = ReceiptDensity.Compact,
        emphasizeTotal = false,
    )
}