package com.yandey.kmplate.integrity

import com.yandey.kmplate.core.security.integrity.DeviceIntegrity
import com.yandey.kmplate.core.security.integrity.IntegrityFinding

/** A device on which exactly [findings] are found. Change it to what a later check finds. */
class FakeDeviceIntegrity(var findings: List<IntegrityFinding> = emptyList()) : DeviceIntegrity {
    override suspend fun findings(): List<IntegrityFinding> = findings
}