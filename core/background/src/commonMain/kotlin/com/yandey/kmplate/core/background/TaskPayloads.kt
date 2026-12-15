package com.yandey.kmplate.core.background

import com.yandey.kmplate.core.common.result.Result
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * Encodes and decodes task payloads. Unknown keys are ignored and defaults are written, so a payload class can gain
 * fields with defaults between releases and a payload stored by an older release still decodes.
 */
internal object TaskPayloads {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun <P : Any> encode(serializer: KSerializer<P>, payload: P): Result<String, ScheduleError> {
        val encoded = json.encodeToString(serializer, payload)
        return if (encoded.encodeToByteArray().size > MAX_PAYLOAD_BYTES) {
            Result.Failure(ScheduleError.PayloadTooLarge)
        } else {
            Result.Success(encoded)
        }
    }

    /** The payload, or the exception that makes it undecodable (a retry can't fix that). */
    fun <P : Any> decode(serializer: KSerializer<P>, encoded: String): DecodedPayload<P> = try {
        DecodedPayload.Decoded(json.decodeFromString(serializer, encoded))
    } catch (e: SerializationException) {
        DecodedPayload.Undecodable(e)
    } catch (e: IllegalArgumentException) {
        DecodedPayload.Undecodable(e)
    }
}

internal sealed interface DecodedPayload<out P> {
    data class Decoded<P>(val payload: P) : DecodedPayload<P>

    data class Undecodable(val cause: Exception) : DecodedPayload<Nothing>
}