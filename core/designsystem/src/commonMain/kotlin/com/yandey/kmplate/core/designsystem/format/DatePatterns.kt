package com.yandey.kmplate.core.designsystem.format

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

/** The locale's pattern for a date in [style], followed by hours and minutes when [withTime]. */
internal expect fun stylePattern(
    style: DateDisplay.Style,
    withTime: Boolean,
    localeTag: String,
): String

/** The locale's pattern for the parts in [fields] (a skeleton). On Android only on a device. */
internal expect fun skeletonPattern(fields: String, localeTag: String): String

/** The locale's pattern for hours, minutes and seconds. */
internal expect fun timePattern(hourCycle: HourCycle, localeTag: String): String

/** [dateTime] as written in [pattern], with the locale's names. */
internal expect fun formatPattern(
    dateTime: LocalDateTime,
    pattern: String,
    localeTag: String,
): String

/** "5 minutes ago", "yesterday", "in 2 days". On Android only on a device. */
internal expect fun relativeText(time: RelativeTime, localeTag: String): String

/** Two dates without repeating what they share: "Dec 3 – 5, 2026". On Android only on a device. */
internal expect fun rangeText(
    start: LocalDate,
    end: LocalDate,
    fields: String,
    localeTag: String,
): String