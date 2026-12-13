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
/**
 * Color overrides for [LabeledRadioButton]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property selectedColor The selected color.
 * @property unselectedColor The unselected color.
 */
@Immutable
public data class LabeledRadioButtonColors(
    val selectedColor: Color = Color.Unspecified,
    val unselectedColor: Color = Color.Unspecified,
)

/** Default values for [LabeledRadioButton]. */
public object LabeledRadioButtonDefaults {
    /** [LabeledRadioButtonColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    public fun colors(selectedColor: Color = Color.Unspecified, unselectedColor: Color = Color.Unspecified): LabeledRadioButtonColors =
        LabeledRadioButtonColors(selectedColor, unselectedColor)
}

/** One option of a group with its [label]; the whole row is the touch target. */
@Composable
public fun LabeledRadioButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    colors: LabeledRadioButtonColors = LabeledRadioButtonDefaults.colors(),
    labelStyle: TextStyle? = null,
    spacing: Dp = Dp.Unspecified,
) {
    LabeledRow(
        modifier = modifier.selectable(selected = selected, onClick = onClick, enabled = enabled, role = Role.RadioButton),
        label = label,
        labelFirst = false,
        enabled = enabled,
        labelStyle = labelStyle,
        spacing = spacing.takeOrElse { LabeledCheckSpacing },
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
            enabled = enabled,
            colors = RadioButtonDefaults.colors(selectedColor = colors.selectedColor, unselectedColor = colors.unselectedColor),
        )
    }
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun LabeledRadioButtonStatesPreview() {
    Column(Modifier.padding(Spacing.L)) {
        LabeledRadioButton(label = "Selected", onClick = {}, selected = true)
        LabeledRadioButton(label = "Unselected", onClick = {})
        LabeledRadioButton(label = "Disabled", onClick = {}, enabled = false)
    }
}