package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yandey.kmplate.core.designsystem.generated.resources.Res
import com.yandey.kmplate.core.designsystem.generated.resources.cd_decrease_by
import com.yandey.kmplate.core.designsystem.generated.resources.cd_increase_by
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.Spacing
import com.yandey.kmplate.core.designsystem.theme.StateOpacity
import org.jetbrains.compose.resources.stringResource

/** The stepper's container: outlined, tonal, or filled. */
public enum class StepperStyle { Outlined, Tonal, Filled }

/** Pill = fully round ends, Box = a rounded rectangle. */
public enum class StepperShape { Pill, Box }

/**
 * Color overrides for [QuantityStepper]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property containerColor The container color.
 * @property contentColor The content color.
 */
@Immutable
public data class QuantityStepperColors(
    val containerColor: Color = Color.Unspecified,
    val contentColor: Color = Color.Unspecified,
)

/** Default values for [QuantityStepper]. */
public object QuantityStepperDefaults {
    /** [QuantityStepperColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    public fun colors(containerColor: Color = Color.Unspecified, contentColor: Color = Color.Unspecified): QuantityStepperColors =
        QuantityStepperColors(containerColor, contentColor)
}

/** `spec.tokens.sizes` of QuantityStepper: height (and button side), icon, minimum value width and the value's text style. */
internal data class StepperSizeTokens(
    val height: Dp,
    val iconSize: Dp,
    val valueWidth: Dp,
    val textStyle: (Typography) -> TextStyle,
)

internal val ComponentSize.stepperTokens: StepperSizeTokens
    get() = when (this) {
        ComponentSize.ExtraSmall -> StepperSizeTokens(32.dp, 18.dp, 32.dp, Typography::labelLarge)
        ComponentSize.Small -> StepperSizeTokens(40.dp, 20.dp, 40.dp, Typography::titleSmall)
        ComponentSize.Medium -> StepperSizeTokens(48.dp, 24.dp, 52.dp, Typography::titleMedium)
        ComponentSize.Large -> StepperSizeTokens(56.dp, 24.dp, 64.dp, Typography::titleLarge)
        ComponentSize.ExtraLarge -> StepperSizeTokens(72.dp, 32.dp, 80.dp, Typography::headlineSmall)
    }

/** [value] moved by [delta] and kept in [min]..[max] (a [max] below [min] collapses to [min]); never overflows. */
internal fun stepValue(
    value: Int,
    delta: Int,
    min: Int,
    max: Int,
): Int = (value.toLong() + delta).coerceIn(min.toLong(), maxOf(min, max).toLong()).toInt()

private const val BOX_RADIUS_FRACTION = 0.25f

/**
 * Picks a whole number by tapping minus and plus: tickets, guests, items in a cart. [onValueChange] gets the new value,
 * already kept in [min]..[max]; each button is disabled at its bound. Screen readers announce the new value.
 */
@Composable
public fun QuantityStepper(
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    min: Int = 0,
    max: Int = 10,
    step: Int = 1,
    size: ComponentSize = ComponentSize.Small,
    style: StepperStyle = StepperStyle.Outlined,
    shape: StepperShape = StepperShape.Pill,
    enabled: Boolean = true,
    colors: QuantityStepperColors = QuantityStepperDefaults.colors(),
    textStyle: TextStyle? = null,
    border: BorderStroke? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val tokens = size.stepperTokens
    val shown = stepValue(value, 0, min, max)
    val stepBy = step.coerceAtLeast(1)
    val (styleContainer, styleContent) = when (style) {
        StepperStyle.Outlined -> Color.Transparent to scheme.onSurface
        StepperStyle.Tonal -> scheme.secondaryContainer to scheme.onSecondaryContainer
        StepperStyle.Filled -> scheme.primary to scheme.onPrimary
    }
    val container = colors.containerColor.takeOrElse { styleContainer }
    Surface(
        modifier = modifier,
        shape = if (shape == StepperShape.Pill) CircleShape else RoundedCornerShape(tokens.height * BOX_RADIUS_FRACTION),
        color = if (enabled || container == Color.Transparent) container else scheme.onSurface.copy(alpha = StateOpacity.DISABLED_CONTAINER),
        contentColor = if (enabled) colors.contentColor.takeOrElse { styleContent } else scheme.onSurface.copy(alpha = StateOpacity.DISABLED_CONTENT),
        border = border ?: if (style == StepperStyle.Outlined) BorderStroke(DefaultBorderWidth, scheme.outlineVariant) else null,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepButton(AppIcons.Remove, stringResource(Res.string.cd_decrease_by, stepBy), enabled && shown > min, tokens) {
                onValueChange(stepValue(shown, -stepBy, min, max))
            }
            Text(
                shown.toString(),
                modifier = Modifier.widthIn(min = tokens.valueWidth).semantics { liveRegion = LiveRegionMode.Polite },
                style = textStyle ?: tokens.textStyle(MaterialTheme.typography),
                textAlign = TextAlign.Center,
            )
            StepButton(AppIcons.Add, stringResource(Res.string.cd_increase_by, stepBy), enabled && shown < max, tokens) {
                onValueChange(stepValue(shown, stepBy, min, max))
            }
        }
    }
}

/** The button fills the stepper's height (a size token); the 48 dp touch target wraps it on smaller sizes. */
@Composable
private fun StepButton(
    icon: Painter,
    contentDescription: String,
    enabled: Boolean,
    tokens: StepperSizeTokens,
    onClick: () -> Unit,
) {
    val content = LocalContentColor.current
    IconButton(
        onClick = onClick,
        modifier = Modifier.minimumInteractiveComponentSize().size(tokens.height),
        enabled = enabled,
        colors = IconButtonDefaults.iconButtonColors(contentColor = content, disabledContentColor = content.copy(alpha = StateOpacity.DISABLED_CONTENT)),
    ) {
        Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(tokens.iconSize))
    }
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun QuantityStepperStylesPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        StepperStyle.entries.forEach { style ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
                QuantityStepper(value = 2, onValueChange = {}, style = style)
                QuantityStepper(value = 2, onValueChange = {}, style = style, shape = StepperShape.Box)
            }
        }
    }
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun QuantityStepperStatesPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        QuantityStepper(value = 0, onValueChange = {})
        QuantityStepper(value = 10, onValueChange = {})
        QuantityStepper(value = 4, onValueChange = {}, enabled = false, style = StepperStyle.Tonal)
        ComponentSize.entries.forEach { QuantityStepper(value = 3, onValueChange = {}, size = it) }
    }
}