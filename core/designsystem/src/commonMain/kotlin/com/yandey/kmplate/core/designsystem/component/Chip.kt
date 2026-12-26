package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yandey.kmplate.core.designsystem.generated.resources.Res
import com.yandey.kmplate.core.designsystem.generated.resources.cd_remove
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.ShapeTokens
import com.yandey.kmplate.core.designsystem.theme.Spacing
import com.yandey.kmplate.core.designsystem.theme.StateOpacity
import org.jetbrains.compose.resources.stringResource

/** Assist: a smart action. Filter: toggles a filter. Input: an entered value (tag, contact). Suggestion: a suggested reply or query. */
enum class ChipType { Assist, Filter, Input, Suggestion }

/**
 * Overrides for Chip. Named apart from M3's `ChipColors` so both can be used in one file.
 *
 * @property containerColor The container color.
 * @property selectedContainerColor The selected container color.
 * @property labelColor The label color.
 */
@Immutable
data class ChipStateColors(
    val containerColor: Color = Color.Unspecified,
    val selectedContainerColor: Color = Color.Unspecified,
    val labelColor: Color = Color.Unspecified,
)

/** Default values for [Chip]. */
object ChipDefaults {
    /** [ChipStateColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    fun colors(
        containerColor: Color = Color.Unspecified,
        selectedContainerColor: Color = Color.Unspecified,
        labelColor: Color = Color.Unspecified,
    ): ChipStateColors = ChipStateColors(containerColor, selectedContainerColor, labelColor)
}

/**
 * A compact element for a choice, a filter, an entered value or a suggested action (M3 Assist / Filter / Input /
 * Suggestion chips). [selected] applies to Filter and Input; a selected Filter chip shows a check. [removable] adds a
 * close icon to an Input chip; [onClick] decides what a tap does (remove, edit, …).
 */
@Composable
fun Chip(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    type: ChipType = ChipType.Assist,
    selected: Boolean = false,
    leadingIcon: Painter? = null,
    removable: Boolean = false,
    elevated: Boolean = false,
    enabled: Boolean = true,
    colors: ChipStateColors = ChipDefaults.colors(),
    textStyle: TextStyle? = null,
    shape: Shape? = null,
    border: BorderStroke? = null,
) {
    val isSelected = selected && (type == ChipType.Filter || type == ChipType.Input)
    val parts = ChipParts(
        label = { Text(text, style = textStyle ?: MaterialTheme.typography.labelLarge) },
        leading = (
            if (isSelected &&
                type == ChipType.Filter
            ) {
                AppIcons.Check
            } else {
                leadingIcon
            }
            )?.let { { Icon(it, contentDescription = null, modifier = Modifier.size(ChipIconSize)) } },
        shape = shape ?: ShapeTokens.Small,
        container = colors.containerColor.takeOrElse { if (elevated) MaterialTheme.colorScheme.surfaceContainerLow else Color.Transparent },
        labelColor = colors.labelColor.takeOrElse { MaterialTheme.colorScheme.onSurfaceVariant },
        elevation = if (elevated) ElevatedStyleElevation else 0.dp,
        // Selected and elevated chips have no outline (spec); otherwise 1 dp outlineVariant unless overridden.
        border = if (isSelected || elevated) null else border ?: defaultChipBorder(enabled),
    )
    M3Chip(type, isSelected, onClick, modifier, enabled, removable, colors, parts)
}

/** What every chip type shares once the overrides are resolved. */
private class ChipParts(
    val label: @Composable () -> Unit,
    val leading: (@Composable () -> Unit)?,
    val shape: Shape,
    val container: Color,
    val labelColor: Color,
    val elevation: Dp,
    val border: BorderStroke?,
)

@Composable
private fun defaultChipBorder(enabled: Boolean): BorderStroke {
    val scheme = MaterialTheme.colorScheme
    return BorderStroke(BorderWidth, if (enabled) scheme.outlineVariant else scheme.onSurface.copy(alpha = StateOpacity.DISABLED_CONTAINER))
}

@Composable
private fun M3Chip(
    type: ChipType,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    removable: Boolean,
    colors: ChipStateColors,
    parts: ChipParts,
) = when (type) {
    ChipType.Assist -> AssistChip(
        onClick = onClick,
        label = parts.label,
        modifier = modifier,
        enabled = enabled,
        leadingIcon = parts.leading,
        shape = parts.shape,
        colors = AssistChipDefaults.assistChipColors(containerColor = parts.container, labelColor = parts.labelColor),
        elevation = AssistChipDefaults.assistChipElevation(elevation = parts.elevation),
        border = parts.border,
    )

    ChipType.Filter -> FilterChip(
        selected = selected,
        onClick = onClick,
        label = parts.label,
        modifier = modifier,
        enabled = enabled,
        leadingIcon = parts.leading,
        shape = parts.shape,
        colors = FilterChipDefaults.filterChipColors(containerColor = parts.container, labelColor = parts.labelColor, selectedContainerColor = colors.selectedContainerColor),
        elevation = FilterChipDefaults.filterChipElevation(elevation = parts.elevation),
        border = parts.border,
    )

    ChipType.Input -> InputChip(
        selected = selected,
        onClick = onClick,
        label = parts.label,
        modifier = modifier,
        enabled = enabled,
        leadingIcon = parts.leading,
        trailingIcon = if (removable) ({ Icon(AppIcons.Close, contentDescription = stringResource(Res.string.cd_remove), modifier = Modifier.size(ChipIconSize)) }) else null,
        shape = parts.shape,
        colors = InputChipDefaults.inputChipColors(
            containerColor = parts.container,
            labelColor = parts.labelColor,
            leadingIconColor = MaterialTheme.colorScheme.primary,
            selectedContainerColor = colors.selectedContainerColor,
        ),
        elevation = InputChipDefaults.inputChipElevation(elevation = parts.elevation),
        border = parts.border,
    )

    ChipType.Suggestion -> SuggestionChip(
        onClick = onClick,
        label = parts.label,
        modifier = modifier,
        enabled = enabled,
        icon = parts.leading,
        shape = parts.shape,
        colors = SuggestionChipDefaults.suggestionChipColors(containerColor = parts.container, labelColor = parts.labelColor),
        elevation = SuggestionChipDefaults.suggestionChipElevation(elevation = parts.elevation),
        border = parts.border,
    )
}

private val ChipIconSize = 18.dp
private val BorderWidth = 1.dp

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun ChipStatesPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        ChipType.entries.forEach { type ->
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Chip(text = type.name, onClick = {}, type = type, leadingIcon = AppIcons.CalendarToday)
                Chip(text = "Selected", onClick = {}, type = type, selected = true, removable = true)
                Chip(text = "Elevated", onClick = {}, type = type, elevated = true)
                Chip(text = "Disabled", onClick = {}, type = type, enabled = false)
            }
        }
    }
}