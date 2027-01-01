package com.yandey.kmplate.feature.reports.domain.model

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.Error

/** What can go wrong in the reports feature (kmp-error-handling). */
sealed interface ReportsError : Error {
    /** The draft was over before it was sent (ADR 0044): the user starts again. */
    data object DraftOver : ReportsError

    data class Data(val error: DataError) : ReportsError
}