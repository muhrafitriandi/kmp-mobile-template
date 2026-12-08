package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.takeOrElse
import com.yandey.kmplate.core.designsystem.format.LocaleFormat
import com.yandey.kmplate.core.designsystem.format.currentLocaleTag
import com.yandey.kmplate.core.designsystem.generated.resources.Res
import com.yandey.kmplate.core.designsystem.generated.resources.cd_rate_value
import com.yandey.kmplate.core.designsystem.generated.resources.cd_rating_value
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.preview.PreviewRtl
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.Spacing
import com.yandey.kmplate.core.designsystem.theme.StateOpacity
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

enum class RatingIcon { Star, Heart, Circle }

@Immutable
data class RatingBarColors(
    val activeColor: Color = Color.Unspecified,
    val inactiveColor: Color = Color.Unspecified,
)

object RatingBarDefaults {
    fun colors(activeColor: Color = Color.Unspecified, inactiveColor: Color = Color.Unspecified) = RatingBarColors(activeColor, inactiveColor)
}

/**
 * Shows or picks a rating out of [max], in whole or (with [allowHalf]) half steps. Tapping the start half of an icon
 * (the left, or the right in right-to-left layouts) picks the half step. [readOnly] shows the rating only; [showValue] adds the number ("3.5").
 */
@Composable
fun RatingBar(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    max: Int = 5,
    allowHalf: Boolean = true,
    icon: RatingIcon = RatingIcon.Star,
    iconSize: Dp = Dp.Unspecified,
    spacing: Dp = Dp.Unspecified,
    readOnly: Boolean = false,
    showValue: Boolean = false,
    enabled: Boolean = true,
    colors: RatingBarColors = RatingBarDefaults.colors(),
) {
    val scheme = MaterialTheme.colorScheme
    val shown = RatingMath.round(value, allowHalf)
    val interactive = enabled && !readOnly
    val active = if (enabled) colors.activeColor.takeOrElse { scheme.primary } else scheme.onSurface.copy(alpha = StateOpacity.DISABLED_CONTENT)
    val inactive = if (enabled) colors.inactiveColor.takeOrElse { scheme.outlineVariant } else scheme.onSurface.copy(alpha = StateOpacity.DISABLED_CONTAINER)
    val glyph = ratingPainter(icon)
    val size = iconSize.takeOrElse { DefaultIconSize }
    val summary = stringResource(Res.string.cd_rating_value, RatingMath.format(shown), max)
    Row(
        modifier.then(if (interactive) Modifier else Modifier.semantics(mergeDescendants = true) { contentDescription = summary }),
        horizontalArrangement = Arrangement.spacedBy(spacing.takeOrElse { DefaultSpacing }),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(max) { index ->
            Box(Modifier.size(size)) {
                RatingGlyph(glyph, fill = (shown - index).coerceIn(0f, 1f), active = active, inactive = inactive, size = size)
                if (interactive) RatingTargets(index, max, allowHalf, onValueChange)
            }
        }
        if (showValue) {
            Text(
                RatingMath.format(shown),
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) scheme.onSurfaceVariant else scheme.onSurface.copy(alpha = StateOpacity.DISABLED_CONTENT),
                modifier = Modifier.padding(start = Spacing.S),
            )
        }
    }
}

/** The inactive icon with the active one on top, clipped to [fill] (0..1) of its width. */
@Composable
private fun RatingGlyph(
    glyph: Painter,
    fill: Float,
    active: Color,
    inactive: Color,
    size: Dp,
) {
    Icon(glyph, contentDescription = null, tint = inactive, modifier = Modifier.size(size))
    if (fill > 0f) {
        val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        Icon(
            glyph,
            contentDescription = null,
            tint = active,
            modifier = Modifier.size(size).drawWithContent {
                val span = RatingMath.fillSpan(this.size.width, fill, rtl)
                clipRect(left = span.start, right = span.endInclusive) { this@drawWithContent.drawContent() }
            },
        )
    }
}

/**
 * Tap targets over one icon: the end half (or the whole icon) picks the whole step, the start half picks the half step.
 * The Row mirrors them in right-to-left layouts, like the icons.
 * Screen readers get one button per whole step; the half step is a touch shortcut.
 */
@Composable
private fun BoxScope.RatingTargets(
    index: Int,
    max: Int,
    allowHalf: Boolean,
    onValueChange: (Float) -> Unit,
) {
    val description = stringResource(Res.string.cd_rate_value, index + 1, max)
    Row(Modifier.matchParentSize()) {
        if (allowHalf) {
            Box(Modifier.weight(1f).fillMaxHeight().clearAndSetSemantics {}.clickable { onValueChange(index + HALF) })
        }
        Box(Modifier.weight(1f).fillMaxHeight().semantics { contentDescription = description }.clickable(role = Role.Button) { onValueChange(index + 1f) })
    }
}

@Composable
private fun ratingPainter(icon: RatingIcon): Painter = when (icon) {
    RatingIcon.Star -> AppIcons.StarFilled
    RatingIcon.Heart -> AppIcons.FavoriteFilled
    RatingIcon.Circle -> AppIcons.CircleFilled
}

/** The rating math RatingBar shows: rounding to its steps and the one-decimal number. */
internal object RatingMath {
    /** The value as shown: to the nearest half (or whole) step. */
    fun round(value: Float, allowHalf: Boolean): Float = if (allowHalf) (value * 2).roundToInt() / 2f else value.roundToInt().toFloat()

    /** The part of an icon [width] wide that the active color covers: [fill] (0..1) from the start edge, the right one in RTL. */
    fun fillSpan(
        width: Float,
        fill: Float,
        rtl: Boolean,
    ): ClosedFloatingPointRange<Float> = if (rtl) width * (1 - fill)..width else 0f..width * fill

    /** One decimal in the locale's style: "3.5" in en-US, "3,5" in id-ID. */
    fun format(value: Float, localeTag: String = currentLocaleTag()): String = LocaleFormat.decimal(value.toDouble(), 1, localeTag)
}

private const val HALF = 0.5f
private val DefaultIconSize = 24.dp
private val DefaultSpacing = 4.dp

@PreviewLightDark
@PreviewFontScale
@PreviewRtl
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun RatingBarStatesPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        RatingIcon.entries.forEach { RatingBar(value = 3.5f, onValueChange = {}, icon = it, showValue = true) }
        RatingBar(value = 4f, onValueChange = {}, max = 10, allowHalf = false, iconSize = 16.dp, readOnly = true)
        RatingBar(value = 2.5f, onValueChange = {}, enabled = false)
    }
}