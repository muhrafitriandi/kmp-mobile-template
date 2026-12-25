package com.yandey.kmplate.core.network.serialization

import com.yandey.kmplate.core.common.date.DateInput
import com.yandey.kmplate.core.common.result.getOrNull
import kotlinx.datetime.LocalDate
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.nullable
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlin.time.Instant

/**
 * A DTO's field with a moment, read with [input] from a JSON string or number. The app's own backend has [ApiDateSerializer]; make
 * another one only for a second backend that writes dates in its own way:
 *
 * ```
 * internal object PartnerDateSerializer : DateSerializer(DateInput(DateInputFormat.Pattern("dd/MM/yyyy HH:mm"), zone = TimeZone.of("Asia/Jakarta")))
 * ```
 *
 * A missing or unreadable date is null, so one bad field never fails the whole response. When the reason matters, keep the field
 * a `String?` and call [DateInput.parse]. A request writes ISO 8601 in UTC.
 */
open class DateSerializer(input: DateInput) : TextOrNullSerializer<Instant>("DateSerializer", { input.parse(it).getOrNull() })

/**
 * A DTO's field with a calendar day (a due date, a birthday), read like [DateSerializer]. Use it wherever the time of day means
 * nothing: a day kept as a moment shows as the day before in a time zone further west. A request writes `2027-01-25`.
 */
open class DaySerializer(input: DateInput) : TextOrNullSerializer<LocalDate>("DaySerializer", { input.parseDay(it).getOrNull() })

/** A value the backend writes as a string or a number, and null when [read] can't make sense of it. */
@OptIn(ExperimentalSerializationApi::class)
sealed class TextOrNullSerializer<T : Any>(
    name: String,
    private val read: (String?) -> T?,
) : KSerializer<T?> {
    final override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("com.yandey.kmplate.core.network.serialization.$name", PrimitiveKind.STRING).nullable

    final override fun deserialize(decoder: Decoder): T? {
        // An object or a list where the date should be is unreadable too.
        val text = when (decoder) {
            is JsonDecoder -> (decoder.decodeJsonElement() as? JsonPrimitive)?.contentOrNull
            else -> if (decoder.decodeNotNullMark()) decoder.decodeString() else decoder.decodeNull()
        }
        return read(text)
    }

    final override fun serialize(encoder: Encoder, value: T?) {
        if (value == null) encoder.encodeNull() else encoder.encodeString(value.toString())
    }
}