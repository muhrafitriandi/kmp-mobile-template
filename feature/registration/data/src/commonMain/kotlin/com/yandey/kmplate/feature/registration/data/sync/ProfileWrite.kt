package com.yandey.kmplate.feature.registration.data.sync

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** A profile queued to be sent (ADR 0027): the payload of a `registration.profile` write. Only gains fields with defaults. */
@Serializable
internal data class ProfileWrite(
    @SerialName("username") val username: String,
    @SerialName("email") val email: String,
    @SerialName("age") val age: Int,
)

/** The registration's queue in the outbox. Stored with every write: never rename it after release. */
internal const val PROFILE_WRITES = "registration.profile"

/** Reads a queued write written by an older or newer release: unknown fields are skipped. */
internal val ProfileWriteJson = Json { ignoreUnknownKeys = true }