package com.yandey.kmplate.core.presentation.form

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import com.yandey.kmplate.core.designsystem.component.LabeledCheckbox
import com.yandey.kmplate.core.designsystem.theme.Spacing
import com.yandey.kmplate.core.presentation.text.asString

/** [LabeledCheckbox] bound to a checkbox [field], with its visible error under it (the checkbox has no supporting line). */
@Composable
public fun FormCheckbox(
    field: FieldState,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val error = field.visibleError?.asString()
    Column(modifier) {
        LabeledCheckbox(
            label = label,
            onClick = { onCheckedChange(!field.checked) },
            modifier = Modifier.semantics { if (error != null) error(error) },
            state = ToggleableState(field.checked),
            isError = error != null,
            enabled = enabled,
        )
        if (error != null) {
            Text(
                text = error,
                modifier = Modifier.padding(horizontal = Spacing.L),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}