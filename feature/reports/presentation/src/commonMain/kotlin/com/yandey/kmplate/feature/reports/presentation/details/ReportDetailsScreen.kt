package com.yandey.kmplate.feature.reports.presentation.details

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.yandey.kmplate.core.designsystem.component.InputField
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.preview.PreviewRtl
import com.yandey.kmplate.feature.reports.domain.model.ReportDraft
import com.yandey.kmplate.feature.reports.presentation.ReportStep
import com.yandey.kmplate.feature.reports.presentation.ReportStepScreen
import com.yandey.kmplate.feature.reports.presentation.generated.resources.Res
import com.yandey.kmplate.feature.reports.presentation.generated.resources.reports_details_label
import com.yandey.kmplate.feature.reports.presentation.generated.resources.reports_next
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ReportDetailsScreen(state: ReportDetailsUiState, onEvent: (ReportDetailsUiEvent) -> Unit) {
    ReportStepScreen(
        step = ReportStep.DETAILS,
        nextText = stringResource(Res.string.reports_next),
        nextEnabled = !state.details.isNullOrBlank(),
        onNext = { onEvent(ReportDetailsUiEvent.Next) },
        onBack = { onEvent(ReportDetailsUiEvent.Back) },
    ) {
        InputField(
            value = state.details.orEmpty(),
            onValueChange = { onEvent(ReportDetailsUiEvent.DetailsChanged(it)) },
            label = stringResource(Res.string.reports_details_label),
            enabled = state.details != null,
            singleLine = false,
            maxLength = ReportDraft.DETAILS_MAX_LENGTH,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@PreviewFontScale
@PreviewLightDark
@PreviewRtl
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun ReportDetailsPreview() {
    ReportDetailsScreen(ReportDetailsUiState(details = "The list stays empty after I open the app."), onEvent = {})
}