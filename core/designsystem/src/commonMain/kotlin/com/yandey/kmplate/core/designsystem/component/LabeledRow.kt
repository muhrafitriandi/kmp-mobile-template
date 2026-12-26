package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.takeOrElse
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.Spacing
import com.yandey.kmplate.core.designsystem.theme.StateOpacity
/** Control and label in one 48 dp row. A label first takes the free width, so the control sits at the end. */
@Composable
internal fun LabeledRow(
    modifier: Modifier,
    label: String,
    labelFirst: Boolean,
    enabled: Boolean,
    labelStyle: TextStyle?,
    spacing: Dp,
    control: @Composable RowScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier.heightIn(min = LabeledRowMinHeight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing),
    ) {
        val text: @Composable () -> Unit = {
            Text(
                text = label,
                style = labelStyle ?: MaterialTheme.typography.bodyLarge,
                color = if (enabled) scheme.onSurface else scheme.onSurface.copy(alpha = StateOpacity.DISABLED_CONTENT),
                modifier = if (labelFirst) Modifier.weight(1f) else Modifier,
            )
        }
        if (labelFirst) text()
        control()
        if (!labelFirst) text()
    }
}

internal val LabeledRowMinHeight = 48.dp
private val ControlSpaceSize = 40.dp
internal val LabeledCheckSpacing = 4.dp
internal val LabeledSwitchSpacing = 16.dp

/** As much space as the state layer of a checkbox or radio button takes, so the label keeps its distance from the control. */
@Composable
internal fun ControlSpace(control: @Composable () -> Unit) {
    Box(Modifier.size(ControlSpaceSize), contentAlignment = Alignment.Center) { control() }
}