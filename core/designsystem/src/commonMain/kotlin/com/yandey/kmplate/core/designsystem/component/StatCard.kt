package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.money.Currency
import com.yandey.kmplate.core.designsystem.money.MoneyConfig
import com.yandey.kmplate.core.designsystem.money.MoneyFormat
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.ShapeTokens
import com.yandey.kmplate.core.designsystem.theme.Spacing
import kotlin.math.abs
import kotlin.math.roundToLong

/** Number = grouped digits, Money = minor units of the currency (MoneyFormat), Percent = tenths of a percent. */
enum class StatFormat { Number, Money, Percent }

/**
 * Color overrides for [StatCard]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property containerColor The container color.
 * @property valueColor The value color.
 * @property sparklineColor The sparkline color.
 */
@Immutable
data class StatCardColors(
    val containerColor: Color = Color.Unspecified,
    val valueColor: Color = Color.Unspecified,
    val sparklineColor: Color = Color.Unspecified,
)

/** Default values for [StatCard]. */
object StatCardDefaults {
    /** [StatCardColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    fun colors(
        containerColor: Color = Color.Unspecified,
        valueColor: Color = Color.Unspecified,
        sparklineColor: Color = Color.Unspecified,
    ): StatCardColors = StatCardColors(containerColor, valueColor, sparklineColor)
}

private val PlainNumber = MoneyConfig.of(Currency.USD, fractionDigits = 0)
private val TenthsNumber = MoneyConfig.of(Currency.USD, fractionDigits = 1)
private const val TENTHS = 10
private const val DELTA_LIMIT = 1e9f
private const val SPARKLINE_FILL_ALPHA = 0.18f
private val SparklineHeight = 36.dp
private val SparklineWidth = 110.dp
private val TrendChipHeight = 24.dp
private val TrendIconSize = 16.dp
private val SparklineStroke = 2.dp
private val LabelIconSize = 20.dp

/** The value as the card shows it: "4,820,000,000", "Rp 4.820.000.000", "12.4%". Integer math only. */
internal fun formatStatValue(
    value: Long,
    format: StatFormat,
    currency: Currency,
): String = when (format) {
    StatFormat.Number -> (if (value < 0) "-" else "") + MoneyFormat.number(value, PlainNumber)
    StatFormat.Money -> MoneyFormat.format(value, MoneyConfig.of(currency))
    StatFormat.Percent -> (if (value < 0) "-" else "") + MoneyFormat.number(value, TenthsNumber) + "%"
}

/** The change rounded to one decimal with its sign: "+12.4%", "-3.0%", "0.0%". NaN reads as no change. */
internal fun formatDelta(deltaPercent: Float): String {
    val tenths = if (deltaPercent.isNaN()) 0L else (deltaPercent.coerceIn(-DELTA_LIMIT, DELTA_LIMIT) * TENTHS).roundToLong()
    val sign = if (tenths > 0) {
        "+"
    } else if (tenths < 0) {
        "-"
    } else {
        ""
    }
    val magnitude = abs(tenths)
    return "$sign${magnitude / TENTHS}.${magnitude % TENTHS}%"
}

/** [points] scaled into [size], first point at the left, highest at the top; a flat series sits in the middle. */
internal fun sparklinePoints(points: List<Float>, size: Size): List<Offset> {
    if (points.size < 2) return emptyList()
    val min = points.min()
    val range = points.max() - min
    val step = size.width / (points.size - 1)
    return points.mapIndexed { index, value ->
        val level = if (range == 0f) 0.5f else (value - min) / range
        Offset(index * step, size.height * (1 - level))
    }
}

/**
 * One number that matters, how it changed and its recent trend, for dashboards, wallets and fitness summaries.
 * [deltaPercent] shows as a chip, green or red by [positiveIsGood]; [sparkline] draws with [showSparkline].
 */
@Composable
fun StatCard(
    label: String,
    value: Long,
    modifier: Modifier = Modifier,
    format: StatFormat = StatFormat.Number,
    currency: Currency = Currency.USD,
    deltaPercent: Float = 0f,
    positiveIsGood: Boolean = true,
    showSparkline: Boolean = false,
    sparkline: List<Float> = emptyList(),
    icon: Painter? = null,
    style: CardStyle = CardStyle.Filled,
    colors: StatCardColors = StatCardDefaults.colors(),
    valueStyle: TextStyle? = null,
    shape: Shape? = null,
    border: BorderStroke? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val content: @Composable ColumnScope.() -> Unit = {
        Column(Modifier.padding(Spacing.L).semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                icon?.let { Icon(it, contentDescription = null, modifier = Modifier.size(LabelIconSize), tint = scheme.onSurfaceVariant) }
                Text(label, color = scheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
            }
            Text(
                formatStatValue(value, format, currency),
                modifier = Modifier.shrinkToFit(),
                color = colors.valueColor.takeOrElse { scheme.onSurface },
                style = (valueStyle ?: MaterialTheme.typography.headlineMedium).copy(fontFeatureSettings = "tnum"),
                maxLines = 1,
            )
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
                TrendChip(formatDelta(deltaPercent), positiveIsGood)
                if (showSparkline && sparkline.size > 1) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.BottomEnd) {
                        Sparkline(sparkline, colors.sparklineColor.takeOrElse { scheme.primary }, Modifier.widthIn(max = SparklineWidth).fillMaxWidth().height(SparklineHeight))
                    }
                }
            }
        }
    }
    val cardShape = shape ?: ShapeTokens.Large
    val container = colors.containerColor
    when (style) {
        CardStyle.Elevated -> ElevatedCard(modifier, cardShape, CardDefaults.elevatedCardColors().copy(containerColor = container), content = content)

        CardStyle.Filled -> Card(modifier, cardShape, CardDefaults.cardColors().copy(containerColor = container), border = border, content = content)

        CardStyle.Outlined -> OutlinedCard(
            modifier,
            cardShape,
            CardDefaults.outlinedCardColors().copy(containerColor = container),
            border =
            border ?: CardDefaults.outlinedCardBorder(),
            content = content,
        )
    }
}

/** The rounded change with a trend arrow: green when it goes the good way, red when not, neutral at zero. */
@Composable
private fun TrendChip(delta: String, positiveIsGood: Boolean) {
    val up = delta.startsWith("+")
    val down = delta.startsWith("-")
    val tone = when {
        !up && !down -> StatusTone.Neutral
        up == positiveIsGood -> StatusTone.Success
        else -> StatusTone.Error
    }
    val colors = TagStyle.Tonal.colors(tone, MaterialTheme.colorScheme, AppTheme.extendedColors)
    Surface(shape = ShapeTokens.Medium, color = colors.container, contentColor = colors.content) {
        Row(
            Modifier.heightIn(min = TrendChipHeight).padding(horizontal = Spacing.S),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TagSpacing),
        ) {
            val icon = when {
                up -> AppIcons.TrendingUp
                down -> AppIcons.TrendingDown
                else -> AppIcons.TrendingFlat
            }
            Icon(icon, contentDescription = null, modifier = Modifier.size(TrendIconSize))
            Text(delta, style = MaterialTheme.typography.labelMedium)
        }
    }
}

/** Decorative: the value and the delta already say what the trend means. */
@Composable
private fun Sparkline(
    points: List<Float>,
    color: Color,
    modifier: Modifier,
) {
    Canvas(modifier) {
        val line = sparklinePoints(points, size)
        val path = Path().apply { line.forEachIndexed { index, point -> if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y) } }
        val area = Path().apply {
            addPath(path)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(area, color.copy(alpha = SPARKLINE_FILL_ALPHA))
        drawPath(path, color, style = Stroke(width = SparklineStroke.toPx(), join = StrokeJoin.Round))
    }
}

private val SampleSparkline = listOf(12f, 18f, 15f, 22f, 20f, 28f, 26f, 34f, 31f, 38f)

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun StatCardStylesPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        CardStyle.entries.forEach { StatCard(label = "Bookings", value = 1284, style = it, deltaPercent = 12.4f) }
    }
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun StatCardFormatsPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        StatCard(
            label = "Balance",
            value = 482_000_000_000,
            format = StatFormat.Money,
            currency = Currency.IDR,
            deltaPercent = -3f,
            showSparkline = true,
            sparkline = SampleSparkline,
            icon = AppIcons.Payments,
        )
        StatCard(label = "Churn", value = 124, format = StatFormat.Percent, deltaPercent = -1.2f, positiveIsGood = false)
        StatCard(label = "Visitors", value = 48_200, showSparkline = true, sparkline = SampleSparkline)
    }
}