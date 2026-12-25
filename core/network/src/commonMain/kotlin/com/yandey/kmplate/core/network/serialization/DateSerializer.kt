package com.yandey.kmplate.core.network.serialization

import com.yandey.kmplate.core.common.date.DateInput
import com.yandey.kmplate.core.common.result.getOrNull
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
 * A DTO's date field, read with [input] from a JSON string or number:
 *
 * ```
 * internal object ApiDateSerializer : DateSerializer(ApiDates)
 *
 * @Serializable(ApiDateSerializer::class) @SerialName("published_at") val publishedAt: Instant? = null
 * ```
 *
 * A missing or unreadable date is null, so one bad field never fails the whole response. When the reason matters, keep the field
 * a `String?` and call [DateInput.parse]. A request writes ISO 8601 in UTC.
 */
@OptIn(ExperimentalSerializationApi::class)
open class DateSerializer(private val input: DateInput) : KSerializer<Instant?> {
    final override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("com.yandey.kmplate.core.network.serialization.DateSerializer", PrimitiveKind.STRING).nullable

    final override fun deserialize(decoder: Decoder): Instant? {
        // An object or a list where the date should be is unreadable too.
        val text = when (decoder) {
            is JsonDecoder -> (decoder.decodeJsonElement() as? JsonPrimitive)?.contentOrNull
            else -> if (decoder.decodeNotNullMark()) decoder.decodeString() else decoder.decodeNull()
        }
        return input.parse(text).getOrNull()
    }

    final override fun serialize(encoder: Encoder, value: Instant?) {
        if (value == null) encoder.encodeNull() else encoder.encodeString(value.toString())
    }
}