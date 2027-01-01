package com.yandey.kmplate.feature.reports.domain.model

/** The report while the user writes it, over several screens. */
data class ReportDraft(
    val topic: ReportTopic? = null,
    val details: String = "",
) {
    /** Every step is done, so it can be sent. */
    val isComplete: Boolean get() = topic != null && details.isNotBlank()

    companion object {
        const val DETAILS_MAX_LENGTH: Int = 500
    }
}

enum class ReportTopic { CRASH, WRONG_CONTENT, IDEA }