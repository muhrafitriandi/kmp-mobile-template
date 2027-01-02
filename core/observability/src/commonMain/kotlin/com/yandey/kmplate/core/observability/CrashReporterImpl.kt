package com.yandey.kmplate.core.observability

import co.touchlab.kermit.Logger
import com.yandey.kmplate.core.common.report.CrashReporter
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Single

/** Logs every report on the device, and passes it on to the crash reporting service when the app has one ([RemoteCrashReporting]). */
@Single
class CrashReporterImpl(
    logger: Logger,
    @Provided remote: RemoteCrashReporting,
) : CrashReporter {
    private val remote = remote.reporter
    private val logger = logger.withTag(LogTags.CRASH)

    override fun recordException(throwable: Throwable) {
        logger.e(throwable) { throwable.message.orEmpty() }
        remote?.recordException(throwable)
    }

    override fun log(message: String) {
        logger.i { message }
        remote?.log(message)
    }

    override fun setUserId(userId: String?) {
        logger.i { "$USER_ID_LABEL$userId" }
        remote?.setUserId(userId)
    }

    private companion object {
        const val USER_ID_LABEL = "userId="
    }
}