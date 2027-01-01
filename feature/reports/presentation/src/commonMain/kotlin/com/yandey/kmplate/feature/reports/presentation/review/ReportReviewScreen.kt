package com.yandey.kmplate.feature.reports.presentation.review

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.yandey.kmplate.core.designsystem.component.ListRow
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.preview.PreviewRtl
import com.yandey.kmplate.feature.reports.domain.model.ReportDraft
import com.yandey.kmplate.feature.reports.domain.model.ReportTopic
import com.yandey.kmplate.feature.reports.presentation.ReportStep
import com.yandey.kmplate.feature.reports.presentation.ReportStepScreen
import com.yandey.kmplate.feature.reports.presentation.generated.resources.Res
import com.yandey.kmplate.feature.reports.presentation.generated.resources.reports_details_label
import com.yandey.kmplate.feature.reports.presentation.generated.resources.reports_missing
import com.yandey.kmplate.feature.reports.presentation.generated.resources.reports_send
import com.yandey.kmplate.feature.reports.presentation.generated.resources.reports_sending
import com.yandey.kmplate.feature.reports.presentation.generated.resources.reports_topic_question
import com.yandey.kmplate.feature.reports.presentation.mapper.label
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ReportReviewScreen(state: ReportReviewUiState, onEvent: (ReportReviewUiEvent) -> Unit) {
    val missing = stringResource(Res.string.reports_missing)
    ReportStepScreen(
        step = ReportStep.REVIEW,
        nextText = stringResource(if (state.isSending) Res.string.reports_sending else Res.string.reports_send),
        nextEnabled = !state.isSending,
        onNext = { onEvent(ReportReviewUiEvent.Send) },
        onBack = { onEvent(ReportReviewUiEvent.Back) },
    ) {
        Column {
            ListRow(
                headline = state.draft.topic?.let { stringResource(it.label) } ?: missing,
                overline = stringResource(Res.string.reports_topic_question),
                showDivider = true,
            )
            ListRow(headline = state.draft.details.ifBlank { missing }, overline = stringResource(Res.string.reports_details_label))
        }
    }
}

@PreviewFontScale
@PreviewLightDark
@PreviewRtl
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun ReportReviewPreview() {
    ReportReviewScreen(ReportReviewUiState(ReportDraft(ReportTopic.CRASH, "The list stays empty after I open the app.")), onEvent = {})
}