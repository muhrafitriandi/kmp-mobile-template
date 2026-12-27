package com.yandey.kmplate.feature.reports.presentation.mapper

import com.yandey.kmplate.core.presentation.error.toMessage
import com.yandey.kmplate.core.presentation.text.UiText
import com.yandey.kmplate.feature.reports.domain.model.ReportsError
import com.yandey.kmplate.feature.reports.presentation.generated.resources.Res
import com.yandey.kmplate.feature.reports.presentation.generated.resources.reports_draft_over

internal fun ReportsError.toMessage(): UiText = when (this) {
    ReportsError.DraftOver -> UiText.Resource(Res.string.reports_draft_over)
    is ReportsError.Data -> error.toMessage()
}