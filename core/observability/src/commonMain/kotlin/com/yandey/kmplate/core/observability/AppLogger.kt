package com.yandey.kmplate.core.observability

import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import co.touchlab.kermit.loggerConfigInit
import co.touchlab.kermit.platformLogWriter

/** The one app logger (Logcat on Android, OSLog on iOS). Classes get a tagged copy: `logger.withTag(LogTags.NAVIGATION)`. */
public fun createAppLogger(minSeverity: Severity, vararg extraWriters: LogWriter): Logger = Logger(
    config = loggerConfigInit(platformLogWriter(), *extraWriters, minSeverity = minSeverity),
    tag = LogTags.APP,
)

/**
 * Log tags, so a filter in Logcat or Console.app finds every line of one area. `core:network` keeps its own tag
 * (`HttpClientDefaults.LOG_TAG`), because a core module may not depend on another (kmp-module-structure).
 */
public object LogTags {
    /** The default tag, for lines no area owns. */
    public const val APP: String = "KMPlate"

    /** Navigation: routes pushed, popped, refused. */
    public const val NAVIGATION: String = "Navigation"

    /** Crash reporting. */
    public const val CRASH: String = "Crash"

    /** Analytics events. */
    public const val ANALYTICS: String = "Analytics"
}