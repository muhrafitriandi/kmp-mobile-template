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
import androidx.compose.runtime.key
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
 * Color overrides for [LabeledCheckbox]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property checkedColor The checked color.
 * @property uncheckedColor The unchecked color.
 * @property checkmarkColor The checkmark color.
 */
@Immutable
data class LabeledCheckboxColors(
    val checkedColor: Color = Color.Unspecified,
    val uncheckedColor: Color = Color.Unspecified,
    val checkmarkColor: Color = Color.Unspecified,
)

/** Default values for [LabeledCheckbox]. */
object LabeledCheckboxDefaults {
    /** [LabeledCheckboxColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    fun colors(
        checkedColor: Color = Color.Unspecified,
        uncheckedColor: Color = Color.Unspecified,
        checkmarkColor: Color = Color.Unspecified,
    ): LabeledCheckboxColors = LabeledCheckboxColors(checkedColor, uncheckedColor, checkmarkColor)
}

/** A (tri-state) checkbox with its [label]; the whole row is the touch target. [onClick] decides the next [state]. */
@Composable
fun LabeledCheckbox(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    state: ToggleableState = ToggleableState.Off,
    isError: Boolean = false,
    enabled: Boolean = true,
    colors: LabeledCheckboxColors = LabeledCheckboxDefaults.colors(),
    labelStyle: TextStyle? = null,
    spacing: Dp = Dp.Unspecified,
) {
    val scheme = MaterialTheme.colorScheme
    LabeledRow(
        modifier = modifier.triStateToggleable(state = state, onClick = onClick, enabled = enabled, role = Role.Checkbox),
        label = label,
        labelFirst = false,
        enabled = enabled,
        labelStyle = labelStyle,
        spacing = spacing.takeOrElse { LabeledCheckSpacing },
    ) {
        val checkboxColors = CheckboxDefaults.colors(
            checkedColor = if (isError) scheme.error else colors.checkedColor,
            uncheckedColor = if (isError) scheme.error else colors.uncheckedColor,
            checkmarkColor = if (isError) scheme.onError else colors.checkmarkColor,
        )
        // Other colors, as in another theme starts the checkbox again: M3 would fade its colors after the rest of the screen (KMP-6302).
        key(checkboxColors) { ControlSpace { TriStateCheckbox(state = state, onClick = null, enabled = enabled, colors = checkboxColors) } }
    }
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun LabeledCheckboxStatesPreview() {
    Column(Modifier.padding(Spacing.L)) {
        ToggleableState.entries.forEach { LabeledCheckbox(label = "Checkbox ${it.name}", onClick = {}, state = it) }
        LabeledCheckbox(label = "Error", onClick = {}, isError = true)
        LabeledCheckbox(label = "Disabled", onClick = {}, state = ToggleableState.On, enabled = false)
    }
}