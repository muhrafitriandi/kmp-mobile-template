package com.yandey.kmplate.core.observability

import co.touchlab.kermit.Logger
import com.yandey.kmplate.core.common.report.CrashReporter
import org.koin.core.annotation.Single

/** Logging-only implementation until a crash reporting vendor is chosen (kmp-project-conventions skill, "Approved stack" section). */
@Single
class CrashReporterImpl(logger: Logger) : CrashReporter {
    private val logger = logger.withTag(LogTags.CRASH)

    override fun recordException(throwable: Throwable): Unit = logger.e(throwable) { throwable.message.orEmpty() }

    override fun log(message: String): Unit = logger.i { message }

    override fun setUserId(userId: String?): Unit = logger.i { "$USER_ID_LABEL$userId" }

    private companion object {
        const val USER_ID_LABEL = "userId="
    }
}