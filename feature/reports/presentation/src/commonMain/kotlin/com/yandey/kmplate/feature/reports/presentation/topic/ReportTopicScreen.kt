package com.yandey.kmplate.feature.reports.presentation.topic

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.yandey.kmplate.core.designsystem.component.LabeledRadioButton
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.preview.PreviewRtl
import com.yandey.kmplate.core.presentation.form.UnsavedChangesGuard
import com.yandey.kmplate.feature.reports.domain.model.ReportDraft
import com.yandey.kmplate.feature.reports.domain.model.ReportTopic
import com.yandey.kmplate.feature.reports.presentation.ReportStep
import com.yandey.kmplate.feature.reports.presentation.ReportStepScreen
import com.yandey.kmplate.feature.reports.presentation.generated.resources.Res
import com.yandey.kmplate.feature.reports.presentation.generated.resources.reports_next
import com.yandey.kmplate.feature.reports.presentation.generated.resources.reports_topic_question
import com.yandey.kmplate.feature.reports.presentation.mapper.label
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ReportTopicScreen(state: ReportTopicUiState, onEvent: (ReportTopicUiEvent) -> Unit) {
    ReportStepScreen(
        step = ReportStep.TOPIC,
        nextText = stringResource(Res.string.reports_next),
        nextEnabled = state.draft.topic != null,
        onNext = { onEvent(ReportTopicUiEvent.Next) },
        onBack = { onEvent(ReportTopicUiEvent.Back) },
    ) {
        Text(stringResource(Res.string.reports_topic_question), style = MaterialTheme.typography.titleMedium)
        Column(Modifier.selectableGroup()) {
            ReportTopic.entries.forEach { topic ->
                LabeledRadioButton(
                    label = stringResource(topic.label),
                    onClick = { onEvent(ReportTopicUiEvent.TopicPicked(topic)) },
                    selected = topic == state.draft.topic,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
    UnsavedChangesGuard(
        edited = state.hasDraft,
        asking = state.confirmingDiscard,
        onBack = { onEvent(ReportTopicUiEvent.Back) },
        onDiscard = { onEvent(ReportTopicUiEvent.DiscardDraft) },
        onKeepEditing = { onEvent(ReportTopicUiEvent.KeepDraft) },
    )
}

@PreviewFontScale
@PreviewLightDark
@PreviewRtl
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun ReportTopicPreview() {
    ReportTopicScreen(ReportTopicUiState(ReportDraft(ReportTopic.IDEA)), onEvent = {})
}