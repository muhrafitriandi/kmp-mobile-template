package com.yandey.kmplate.core.security.integrity

import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import com.yandey.kmplate.core.common.report.UnexpectedFailures
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Single

@Single
internal class DeviceIntegrityImpl(
    private val checks: List<IntegrityCheck>,
    private val config: IntegrityConfig,
    private val dispatchers: AppDispatchers,
) : DeviceIntegrity {
    override suspend fun findings(): List<IntegrityFinding> {
        if (!config.enabled) return emptyList()
        return withContext(dispatchers.io) { checks.mapNotNull { it.findOrNull() } }
    }

    // The checks ask the system unusual questions, and a device that answers one with an exception must not lose the app.
    @Suppress("TooGenericExceptionCaught")
    private fun IntegrityCheck.findOrNull(): IntegrityFinding? = try {
        find()
    } catch (e: Exception) {
        UnexpectedFailures.report(e)
        null
    }
}