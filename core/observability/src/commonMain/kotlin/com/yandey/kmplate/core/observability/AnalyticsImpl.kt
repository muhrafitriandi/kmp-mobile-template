package com.yandey.kmplate.core.observability

import co.touchlab.kermit.Logger
import org.koin.core.annotation.Single

/** Logging-only implementation until an analytics vendor is chosen (kmp-project-conventions skill, "Approved stack" section). */
@Single
class AnalyticsImpl(logger: Logger) : Analytics {
    private val logger = logger.withTag(LogTags.ANALYTICS)

    override fun logEvent(name: String, params: Map<String, String>) = logger.d { if (params.isEmpty()) name else "$name $params" }

    override fun setUserProperty(name: String, value: String?) = logger.d { "$name=$value" }
}