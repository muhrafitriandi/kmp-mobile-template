package com.yandey.kmplate.feature.reports.data.mapper

import com.yandey.kmplate.feature.reports.data.local.ReportDraftPreferences
import com.yandey.kmplate.feature.reports.domain.model.ReportDraft
import com.yandey.kmplate.feature.reports.domain.model.ReportTopic

internal fun ReportDraftPreferences.toDomain(): ReportDraft = ReportDraft(topic = ReportTopic.entries.firstOrNull { it.name == topic }, details = details)

internal fun ReportDraft.toPreferences(): ReportDraftPreferences = ReportDraftPreferences(topic = topic?.name, details = details)