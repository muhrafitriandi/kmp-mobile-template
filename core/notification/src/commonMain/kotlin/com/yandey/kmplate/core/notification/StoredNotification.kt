package com.yandey.kmplate.core.notification

import com.yandey.kmplate.core.common.report.UnexpectedFailures
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** What the system keeps with a shown notification, and hands back on a tap. */
private val json = Json { ignoreUnknownKeys = true }

internal fun <T> KSerializer<T>.store(value: T): String = json.encodeToString(this, value)

/** Null when an older release stored it in a way this one can't read. */
internal fun <T> KSerializer<T>.restore(stored: String): T? = try {
    json.decodeFromString(this, stored)
} catch (_: SerializationException) {
    UnexpectedFailures.report(IllegalStateException("A shown notification can't be read")) // the cause quotes its texts
    null
}