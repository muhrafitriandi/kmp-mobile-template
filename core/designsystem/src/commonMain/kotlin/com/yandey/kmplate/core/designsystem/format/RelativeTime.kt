package com.yandey.kmplate.core.designsystem.format

import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** The distance between two moments in the one unit a person would use. [amount] is negative in the past. */
internal data class RelativeTime(
    val amount: Int,
    val unit: Unit,
) {
    enum class Unit { NOW, MINUTES, HOURS, DAYS }

    companion object {
        /** Days are calendar days in [timeZone]: from 24 hours on, the evening before last is "2 days ago", not "yesterday". */
        fun between(
            now: Instant,
            instant: Instant,
            timeZone: TimeZone,
        ): RelativeTime {
            val distance = instant - now
            return when {
                distance.absoluteValue < 1.minutes -> RelativeTime(0, Unit.NOW)
                distance.absoluteValue < 1.hours -> RelativeTime(distance.inWholeMinutes.toInt(), Unit.MINUTES)
                distance.absoluteValue < 1.days -> RelativeTime(distance.inWholeHours.toInt(), Unit.HOURS)
                else -> RelativeTime(now.toLocalDateTime(timeZone).date.daysUntil(instant.toLocalDateTime(timeZone).date), Unit.DAYS)
            }
        }
    }
}