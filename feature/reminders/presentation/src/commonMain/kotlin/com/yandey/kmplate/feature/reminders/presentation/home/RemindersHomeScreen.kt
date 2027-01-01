package com.yandey.kmplate.feature.reminders.presentation.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.yandey.kmplate.core.designsystem.component.ButtonStyle
import com.yandey.kmplate.core.designsystem.component.InputField
import com.yandey.kmplate.core.designsystem.component.LabeledRadioButton
import com.yandey.kmplate.core.designsystem.component.PillButton
import com.yandey.kmplate.core.designsystem.component.TopBar
import com.yandey.kmplate.core.designsystem.component.TopBarDefaults
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.layout.ScreenScaffold
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.preview.PreviewRtl
import com.yandey.kmplate.core.designsystem.theme.Spacing
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.Res
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.reminders_cancel
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.reminders_day
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.reminders_hour
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.reminders_remind_me
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.reminders_soon
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.reminders_text_label
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.reminders_title
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.reminders_when_label
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun RemindersHomeScreen(state: RemindersHomeUiState, onEvent: (RemindersHomeUiEvent) -> Unit) {
    ScreenScaffold(
        topBar = {
            TopBar(
                title = stringResource(Res.string.reminders_title),
                navigationIcon = AppIcons.ArrowBack,
                onNavigationClick = { onEvent(RemindersHomeUiEvent.Back) },
                navigationContentDescription = stringResource(TopBarDefaults.backContentDescription),
            )
        },
    ) { contentPadding ->
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(contentPadding).padding(Spacing.L),
            verticalArrangement = Arrangement.spacedBy(Spacing.L),
        ) {
            InputField(
                value = state.text,
                onValueChange = { onEvent(RemindersHomeUiEvent.TextChanged(it)) },
                label = stringResource(Res.string.reminders_text_label),
                maxLength = TEXT_MAX_LENGTH,
                modifier = Modifier.fillMaxWidth(),
            )
            ReminderPicture(state.picture, onEvent)
            Text(stringResource(Res.string.reminders_when_label), style = MaterialTheme.typography.titleMedium)
            Column(Modifier.selectableGroup()) {
                ReminderDelay.entries.forEach { delay ->
                    LabeledRadioButton(
                        label = stringResource(delay.label),
                        onClick = { onEvent(RemindersHomeUiEvent.DelayPicked(delay)) },
                        selected = delay == state.delay,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            PillButton(
                text = stringResource(Res.string.reminders_remind_me),
                onClick = { onEvent(RemindersHomeUiEvent.RemindMe) },
                enabled = state.text.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            )
            PillButton(
                text = stringResource(Res.string.reminders_cancel),
                onClick = { onEvent(RemindersHomeUiEvent.CancelReminder) },
                style = ButtonStyle.Text,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private val ReminderDelay.label: StringResource
    get() = when (this) {
        ReminderDelay.SOON -> Res.string.reminders_soon
        ReminderDelay.HOUR -> Res.string.reminders_hour
        ReminderDelay.DAY -> Res.string.reminders_day
    }

private const val TEXT_MAX_LENGTH = 100

@PreviewFontScale
@PreviewLightDark
@PreviewRtl
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun RemindersHomePreview() {
    RemindersHomeScreen(RemindersHomeUiState(text = "Call the garage"), onEvent = {})
}