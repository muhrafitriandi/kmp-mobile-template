package com.yandey.kmplate.feature.reports.presentation.mapper

import com.yandey.kmplate.feature.reports.domain.model.ReportTopic
import com.yandey.kmplate.feature.reports.presentation.generated.resources.Res
import com.yandey.kmplate.feature.reports.presentation.generated.resources.reports_topic_crash
import com.yandey.kmplate.feature.reports.presentation.generated.resources.reports_topic_idea
import com.yandey.kmplate.feature.reports.presentation.generated.resources.reports_topic_wrong_content
import org.jetbrains.compose.resources.StringResource

internal val ReportTopic.label: StringResource
    get() = when (this) {
        ReportTopic.CRASH -> Res.string.reports_topic_crash
        ReportTopic.WRONG_CONTENT -> Res.string.reports_topic_wrong_content
        ReportTopic.IDEA -> Res.string.reports_topic_idea
    }