package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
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

/** The icon each rating step draws. */
public enum class RatingIcon { Star, Heart, Circle }

/**
 * Color overrides for [RatingBar]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property activeColor The active color.
 * @property inactiveColor The inactive color.
 */
@Immutable
public data class RatingBarColors(
    val activeColor: Color = Color.Unspecified,
    val inactiveColor: Color = Color.Unspecified,
)

/** Default values for [RatingBar]. */
public object RatingBarDefaults {
    /** [RatingBarColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    public fun colors(activeColor: Color = Color.Unspecified, inactiveColor: Color = Color.Unspecified): RatingBarColors = RatingBarColors(activeColor, inactiveColor)
}

/**
 * Shows or picks a rating out of [max], in whole or (with [allowHalf]) half steps. Tapping the start half of an icon
 * (the left, or the right in right-to-left layouts) picks the half step. [readOnly] shows the rating only; [showValue] adds the number ("3.5").
 */
@Composable
public fun RatingBar(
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
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val size = iconSize.takeOrElse { DefaultIconSize }
    val summary = stringResource(Res.string.cd_rating_value, RatingMath.format(shown), max)
    Row(
        modifier.then(if (interactive) Modifier else Modifier.semantics(mergeDescendants = true) { contentDescription = summary }),
        horizontalArrangement = Arrangement.spacedBy(spacing.takeOrElse { DefaultSpacing }),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(max) { index ->
            // One 48 dp target per icon (M3's minimum touch size); where the tap lands picks the half or whole step.
            val target = if (interactive) {
                val description = stringResource(Res.string.cd_rate_value, index + 1, max)
                Modifier.minimumInteractiveComponentSize().size(size).ratingTarget(index, allowHalf, rtl, description, onValueChange)
            } else {
                Modifier.size(size)
            }
            Box(target) {
                RatingGlyph(glyph, fill = (shown - index).coerceIn(0f, 1f), active = active, inactive = inactive, size = size)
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
 * Makes one icon a rating target: a tap on its start half (the right one in RTL) picks the half step, anywhere else
 * the whole step. Screen readers get one button per whole step; the half step is a touch shortcut.
 */
private fun Modifier.ratingTarget(
    index: Int,
    allowHalf: Boolean,
    rtl: Boolean,
    description: String,
    onValueChange: (Float) -> Unit,
): Modifier = semantics {
    contentDescription = description
    role = Role.Button
    onClick {
        onValueChange(index + 1f)
        true
    }
}.pointerInput(index, allowHalf, rtl, onValueChange) {
    detectTapGestures { offset -> onValueChange(RatingMath.pick(index, offset.x, size.width.toFloat(), allowHalf, rtl)) }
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

    /** The value a tap at [x] (px from the icon's left edge, [width] wide) picks on icon [index]: its start half gives the half step. */
    fun pick(
        index: Int,
        x: Float,
        width: Float,
        allowHalf: Boolean,
        rtl: Boolean,
    ): Float {
        val startHalf = if (rtl) x > width / 2 else x < width / 2
        return if (allowHalf && startHalf) index + HALF else index + 1f
    }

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