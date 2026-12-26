package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MultiChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonColors
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.Spacing

/** Single: exactly one option is selected. Multi: any number, each segment toggles. */
enum class SegmentedSelection { Single, Multi }

/**
 * Color overrides for [SegmentedControl]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property activeContainerColor The active container color.
 * @property activeContentColor The active content color.
 * @property inactiveContentColor The inactive content color.
 * @property borderColor The border color.
 */
@Immutable
data class SegmentedControlColors(
    val activeContainerColor: Color = Color.Unspecified,
    val activeContentColor: Color = Color.Unspecified,
    val inactiveContentColor: Color = Color.Unspecified,
    val borderColor: Color = Color.Unspecified,
)

private val SegmentedControlHeight = 40.dp

/** M3's icon in a segment and the space after it. M3 keeps this room in every segment, with or without an icon. */
private val IconRoom = SegmentedButtonDefaults.IconSize + 8.dp

/** How far a large label may go into the 12 dp M3 keeps free at each side of a segment, before it is drawn smaller. */
private val SpareRoom = 8.dp * 2

/**
 * 2–5 connected options (M3 segmented buttons). [selected] holds the selected indexes; [onSelectionChange] gets the
 * new set. Selected segments show a check; with [showIcons], the others show their entry of [icons].
 * Large text is drawn as large as the longest option allows; the check and the icons always stay.
 */
@Composable
fun SegmentedControl(
    options: List<String>,
    selected: Set<Int>,
    onSelectionChange: (Set<Int>) -> Unit,
    modifier: Modifier = Modifier,
    selection: SegmentedSelection = SegmentedSelection.Single,
    showIcons: Boolean = false,
    icons: List<Painter> = emptyList(),
    enabled: Boolean = true,
    colors: SegmentedControlColors = SegmentedControlDefaults.colors(),
    textStyle: TextStyle? = null,
) {
    val m3Colors = colors.toM3()
    val rowModifier = modifier.heightIn(min = SegmentedControlHeight)
    val style = textStyle ?: MaterialTheme.typography.labelLarge
    val labelModifier = Modifier.shrinkTogether(options, style, reserved = IconRoom - SpareRoom)
    val label: @Composable (Int) -> Unit = { index -> Text(options[index], labelModifier, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis) }
    val icon: @Composable (Int) -> Unit = { index ->
        val painter = icons.getOrNull(index)?.takeIf { showIcons }
        // Selected segments keep M3's default check; an empty active slot also never lets M3's label offset animation settle.
        SegmentedButtonDefaults.Icon(
            active = index in selected,
            inactiveContent = painter?.let { { Icon(it, contentDescription = null, modifier = Modifier.size(SegmentedButtonDefaults.IconSize)) } },
        )
    }
    when (selection) {
        SegmentedSelection.Single -> SingleChoiceSegmentedButtonRow(rowModifier) {
            options.indices.forEach { index ->
                SegmentedButton(
                    selected = index in selected,
                    onClick = { onSelectionChange(setOf(index)) },
                    shape = SegmentedButtonDefaults.itemShape(index, options.size),
                    enabled = enabled,
                    colors = m3Colors,
                    icon = { icon(index) },
                    label = { label(index) },
                )
            }
        }

        SegmentedSelection.Multi -> MultiChoiceSegmentedButtonRow(rowModifier) {
            options.indices.forEach { index ->
                SegmentedButton(
                    checked = index in selected,
                    onCheckedChange = { checked -> onSelectionChange(if (checked) selected + index else selected - index) },
                    shape = SegmentedButtonDefaults.itemShape(index, options.size),
                    enabled = enabled,
                    colors = m3Colors,
                    icon = { icon(index) },
                    label = { label(index) },
                )
            }
        }
    }
}

/** Default values for [SegmentedControl]. */
object SegmentedControlDefaults {
    /** [SegmentedControlColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    fun colors(
        activeContainerColor: Color = Color.Unspecified,
        activeContentColor: Color = Color.Unspecified,
        inactiveContentColor: Color = Color.Unspecified,
        borderColor: Color = Color.Unspecified,
    ): SegmentedControlColors = SegmentedControlColors(activeContainerColor, activeContentColor, inactiveContentColor, borderColor)
}

@Composable
private fun SegmentedControlColors.toM3(): SegmentedButtonColors {
    val defaults = SegmentedButtonDefaults.colors()
    val border = borderColor.takeOrElse { defaults.activeBorderColor }
    return defaults.copy(
        activeContainerColor = activeContainerColor.takeOrElse { defaults.activeContainerColor },
        activeContentColor = activeContentColor.takeOrElse { defaults.activeContentColor },
        inactiveContentColor = inactiveContentColor.takeOrElse { defaults.inactiveContentColor },
        activeBorderColor = border,
        inactiveBorderColor = borderColor.takeOrElse { defaults.inactiveBorderColor },
    )
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun SegmentedControlSinglePreview() {
    SegmentedControl(options = listOf("Day", "Week", "Month"), selected = setOf(1), onSelectionChange = {}, modifier = Modifier.padding(Spacing.L))
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun SegmentedControlMultiPreview() {
    SegmentedControl(
        options = listOf("Day", "Week", "Month", "All"),
        selected = setOf(0, 2),
        onSelectionChange = {},
        modifier = Modifier.padding(Spacing.L),
        selection = SegmentedSelection.Multi,
        showIcons = true,
        icons = listOf(AppIcons.CalendarToday, AppIcons.CalendarToday, AppIcons.CalendarToday, AppIcons.FilterList),
    )
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun SegmentedControlDisabledPreview() {
    SegmentedControl(options = listOf("On", "Off"), selected = setOf(0), onSelectionChange = {}, modifier = Modifier.padding(Spacing.L), enabled = false)
}