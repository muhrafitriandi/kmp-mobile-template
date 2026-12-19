package com.yandey.kmplate.feature.backgroundtasks.presentation.mapper

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** `HH:mm:ss` in [timeZone]: the sample is a log, where seconds matter (retries are 10 s apart, the timer counts them). */
internal fun Instant.toClockTime(timeZone: TimeZone): String {
    val time = toLocalDateTime(timeZone).time
    return listOf(time.hour, time.minute, time.second).joinToString(":") { it.toString().padStart(2, '0') }
}