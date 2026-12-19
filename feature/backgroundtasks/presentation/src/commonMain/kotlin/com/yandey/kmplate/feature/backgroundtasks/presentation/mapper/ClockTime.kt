package com.yandey.kmplate.feature.backgroundtasks.presentation.mapper

import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * The wall-clock time in [timeZone], to the second: the sample is a log, where seconds matter (retries are 10 s apart, the
 * timer counts them). The screen formats it in the user's 12- or 24-hour clock (`LocaleFormat.time`).
 */
internal fun Instant.toClockTime(timeZone: TimeZone): LocalTime = toLocalDateTime(timeZone).time