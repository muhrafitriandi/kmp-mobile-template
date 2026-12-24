package com.yandey.kmplate.core.security.integrity

/**
 * Looks for one [IntegritySignal]. Each check is a `@Single` class of its own in androidMain or iosMain, and
 * [DeviceIntegrity] collects them all: a new check needs no registration.
 */
internal fun interface IntegrityCheck {
    /** Looks once. Called off the main thread, again each time the user comes back to the app. Null: nothing found. */
    fun find(): IntegrityFinding?
}

/** For a check that is a plain yes or no. */
internal fun IntegritySignal.findingIf(raised: Boolean): IntegrityFinding? = if (raised) IntegrityFinding(this) else null