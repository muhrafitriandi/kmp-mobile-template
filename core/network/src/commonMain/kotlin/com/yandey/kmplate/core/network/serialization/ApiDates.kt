package com.yandey.kmplate.core.network.serialization

import com.yandey.kmplate.core.common.date.DateInput
import com.yandey.kmplate.core.common.date.DateInputFormat

/**
 * How this app's backend writes dates: ISO 8601 (`2026-12-25T14:30:45+07:00`, `…Z`, `2027-01-25`) and milliseconds since 1970.
 * The one place to change when yours writes them another way: more formats, seconds, or the zone of dates without an offset.
 */
val ApiDates = DateInput(DateInputFormat.Iso, DateInputFormat.EpochMillis)

/** A moment from the backend: `@Serializable(ApiDateSerializer::class) val createdAt: Instant? = null`. */
object ApiDateSerializer : DateSerializer(ApiDates)

/** A calendar day from the backend, the same day for every reader: `@Serializable(ApiDaySerializer::class) val dueDate: LocalDate? = null`. */
object ApiDaySerializer : DaySerializer(ApiDates)