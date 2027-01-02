package com.yandey.kmplate.core.observability

import com.yandey.kmplate.core.common.report.CrashReporter

/**
 * The crash reporting service the platform's app hands to `initKoin`, or null [reporter] when this build has none: then
 * reports are only logged. The service catches uncaught exceptions with its own handler.
 */
class RemoteCrashReporting(val reporter: CrashReporter?)