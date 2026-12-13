package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.takeOrElse
import com.yandey.kmplate.core.designsystem.generated.resources.Res
import com.yandey.kmplate.core.designsystem.generated.resources.cd_color_option
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** The shape of each swatch. */
public enum class SwatchShape { Circle, Rounded, Square }

/** Ring: an outline around the selected swatch. Check: a check mark on it. */
public enum class SwatchSelection { Ring, Check }

/**
 * Picks one color from [colors]: a theme accent, a label color, a highlight. [columns] = null wraps the swatches in
 * rows; a number lays them out as a grid of that many columns. [onColorSelected] gets the tapped index.
 */
@Composable
public fun ColorSwatchPicker(
    colors: List<Color>,
    selectedIndex: Int,
    onColorSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    shape: SwatchShape = SwatchShape.Circle,
    selectionStyle: SwatchSelection = SwatchSelection.Ring,
    swatchSize: Dp = Dp.Unspecified,
    spacing: Dp = Dp.Unspecified,
    columns: Int? = null,
    ringColor: Color = Color.Unspecified,
) {
    val scheme = MaterialTheme.colorScheme
    val size = swatchSize.takeOrElse { DefaultSwatchSize }
    val gap = spacing.takeOrElse { DefaultSpacing }
    val swatchShape: Shape = when (shape) {
        SwatchShape.Circle -> CircleShape
        SwatchShape.Rounded -> RoundedCornerShape(ROUNDED_PERCENT)
        SwatchShape.Square -> RoundedCornerShape(SquareRadius)
    }
    FlowRow(
        modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(gap),
        verticalArrangement = Arrangement.spacedBy(gap),
        maxItemsInEachRow = columns ?: Int.MAX_VALUE,
    ) {
        colors.forEachIndexed { index, color ->
            val selected = index == selectedIndex
            val description = stringResource(Res.string.cd_color_option, index + 1)
            // The ring sits outside the swatch with a surface-colored gap, so every swatch keeps the same footprint.
            Box(
                Modifier
                    .minimumInteractiveComponentSize()
                    .size(size + RingInset * 2)
                    .then(if (selected && selectionStyle == SwatchSelection.Ring) Modifier.border(RingWidth, ringColor.takeOrElse { scheme.onSurface }, swatchShape) else Modifier)
                    .padding(RingInset)
                    .clip(swatchShape)
                    .background(color)
                    .selectable(selected = selected, onClick = { onColorSelected(index) }, role = Role.RadioButton)
                    .semantics { contentDescription = description },
                contentAlignment = Alignment.Center,
            ) {
                if (selected && selectionStyle == SwatchSelection.Check) {
                    Icon(AppIcons.Check, contentDescription = null, tint = scheme.surface, modifier = Modifier.size(size * CHECK_RATIO))
                }
            }
        }
    }
}

private const val ROUNDED_PERCENT = 30
private const val CHECK_RATIO = 0.55f
private val DefaultSwatchSize = 36.dp
private val DefaultSpacing = 12.dp
private val SquareRadius = 4.dp
private val RingWidth = 2.dp
private val RingInset = 4.dp

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun ColorSwatchPickerStatesPreview() {
    val scheme = MaterialTheme.colorScheme
    val palette = listOf(scheme.primary, scheme.secondary, scheme.tertiary, scheme.error, AppTheme.extendedColors.success, AppTheme.extendedColors.warning)
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
        ColorSwatchPicker(colors = palette, selectedIndex = 0, onColorSelected = {})
        ColorSwatchPicker(colors = palette, selectedIndex = 2, onColorSelected = {}, shape = SwatchShape.Rounded, selectionStyle = SwatchSelection.Check)
        ColorSwatchPicker(colors = palette, selectedIndex = 4, onColorSelected = {}, shape = SwatchShape.Square, columns = 3)
    }
}