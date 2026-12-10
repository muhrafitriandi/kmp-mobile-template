package com.yandey.kmplate.core.observability

import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import co.touchlab.kermit.loggerConfigInit
import co.touchlab.kermit.platformLogWriter

/** The one app logger (Logcat on Android, OSLog on iOS). Classes get a tagged copy: `logger.withTag(LogTags.NAVIGATION)`. */
fun createAppLogger(minSeverity: Severity, vararg extraWriters: LogWriter): Logger = Logger(
    config = loggerConfigInit(platformLogWriter(), *extraWriters, minSeverity = minSeverity),
    tag = LogTags.APP,
)

/**
 * Log tags, so a filter in Logcat or Console.app finds every line of one area. `core:network` keeps its own tag
 * (`HttpClientDefaults.LOG_TAG`), because a core module may not depend on another (kmp-module-structure).
 */
object LogTags {
    const val APP = "KMPlate"
    const val NAVIGATION = "Navigation"
    const val CRASH = "Crash"
    const val ANALYTICS = "Analytics"
}