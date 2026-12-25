package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.takeOrElse
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.Spacing
import com.yandey.kmplate.core.designsystem.theme.StateOpacity
/** Which side of the control the label sits on. Start spreads label and control apart, like a settings row. */
enum class LabelPosition { Start, End }

/**
 * Color overrides for [LabeledSwitch]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property checkedTrackColor The checked track color.
 * @property checkedThumbColor The checked thumb color.
 * @property uncheckedTrackColor The unchecked track color.
 */
@Immutable
data class LabeledSwitchColors(
    val checkedTrackColor: Color = Color.Unspecified,
    val checkedThumbColor: Color = Color.Unspecified,
    val uncheckedTrackColor: Color = Color.Unspecified,
)

/** Default values for [LabeledSwitch]. */
object LabeledSwitchDefaults {
    /** [LabeledSwitchColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    fun colors(
        checkedTrackColor: Color = Color.Unspecified,
        checkedThumbColor: Color = Color.Unspecified,
        uncheckedTrackColor: Color = Color.Unspecified,
    ): LabeledSwitchColors = LabeledSwitchColors(checkedTrackColor, checkedThumbColor, uncheckedTrackColor)
}

/** An on/off setting with its [label], like a settings row; the whole row is the touch target. */
@Composable
fun LabeledSwitch(
    label: String,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    checked: Boolean = false,
    thumbIcon: Painter? = null,
    labelPosition: LabelPosition = LabelPosition.Start,
    enabled: Boolean = true,
    colors: LabeledSwitchColors = LabeledSwitchDefaults.colors(),
    labelStyle: TextStyle? = null,
    spacing: Dp = Dp.Unspecified,
) {
    LabeledRow(
        modifier = modifier.toggleable(value = checked, onValueChange = onCheckedChange, enabled = enabled, role = Role.Switch),
        label = label,
        labelFirst = labelPosition == LabelPosition.Start,
        enabled = enabled,
        labelStyle = labelStyle,
        spacing = spacing.takeOrElse { LabeledSwitchSpacing },
    ) {
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            thumbContent = thumbIcon?.let { { Icon(it, contentDescription = null, modifier = Modifier.size(SwitchDefaults.IconSize)) } },
            // copy(), not SwitchDefaults.colors(...): unlike the other M3 color functions, that one takes an
            // Unspecified argument as the color itself, so an override left unset drew no track and no thumb.
            colors = SwitchDefaults.colors().copy(
                checkedTrackColor = colors.checkedTrackColor,
                checkedThumbColor = colors.checkedThumbColor,
                uncheckedTrackColor = colors.uncheckedTrackColor,
            ),
        )
    }
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun LabeledSwitchStatesPreview() {
    Column(Modifier.padding(Spacing.L)) {
        LabeledSwitch(label = "Wi-Fi", onCheckedChange = {}, checked = true, thumbIcon = AppIcons.Check)
        LabeledSwitch(label = "Bluetooth", onCheckedChange = {})
        LabeledSwitch(label = "Label at end", onCheckedChange = {}, labelPosition = LabelPosition.End)
        LabeledSwitch(label = "Disabled", onCheckedChange = {}, checked = true, enabled = false)
    }
}