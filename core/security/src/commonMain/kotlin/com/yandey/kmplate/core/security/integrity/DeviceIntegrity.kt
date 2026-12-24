package com.yandey.kmplate.core.security.integrity

/** What is wrong with this device or this copy of the app, now. What to do about it is the app's `IntegrityPolicy`. */
interface DeviceIntegrity {
    /** Runs every check. Empty when the environment turns them off (`<ENV>_CORE_SECURITY_INTEGRITY_CHECKS_BOOLEAN`). */
    suspend fun findings(): List<IntegrityFinding>
}