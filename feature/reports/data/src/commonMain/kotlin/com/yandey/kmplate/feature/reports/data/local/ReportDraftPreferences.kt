package com.yandey.kmplate.feature.reports.data.local

import com.yandey.kmplate.core.datastore.DataStoreFiles
import com.yandey.kmplate.core.datastore.JsonDataStoreSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The stored shape. [topic] is stored by name: a name this version doesn't know reads as none. */
@Serializable
internal data class ReportDraftPreferences(
    @SerialName("topic") val topic: String? = null,
    @SerialName("details") val details: String = "",
)

internal object ReportDraftSerializer : JsonDataStoreSerializer<ReportDraftPreferences>(ReportDraftPreferences(), ReportDraftPreferences.serializer())

internal object ReportFiles {
    const val DRAFT = "reports_draft" + DataStoreFiles.EXTENSION
}