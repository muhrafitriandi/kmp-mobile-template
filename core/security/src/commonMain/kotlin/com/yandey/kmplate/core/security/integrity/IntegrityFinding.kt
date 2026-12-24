package com.yandey.kmplate.core.security.integrity

/**
 * One [signal] that is raised on this device.
 *
 * @property signal What was found.
 * @property details What it was found in, for the message to the user: names of apps, for example. Empty when the signal says it all. Never logged or sent anywhere.
 */
data class IntegrityFinding(
    val signal: IntegritySignal,
    val details: List<String> = emptyList(),
)