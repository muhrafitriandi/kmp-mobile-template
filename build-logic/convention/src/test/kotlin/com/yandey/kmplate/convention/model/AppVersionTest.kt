package com.yandey.kmplate.convention.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class AppVersionTest {
    @Test
    fun theCodeIsDerivedFromTheVersionName() {
        assertEquals(1_000_000, AppVersion.code("1.0.0"))
        assertEquals(1_002_003, AppVersion.code("1.2.3"))
        assertEquals(1, AppVersion.code("0.0.1"))
        assertEquals(2_099_999_999, AppVersion.code("2099.999.999"))
    }

    @Test
    fun everyLaterReleaseGetsAHigherCode() {
        val releases = listOf("0.1.0", "0.1.1", "0.2.0", "0.10.0", "0.999.999", "1.0.0", "1.0.1", "1.1.0", "2.0.0", "10.0.0")
        val codes = releases.map(AppVersion::code)
        assertTrue(codes.zipWithNext().all { (a, b) -> a < b }, "$releases → $codes")
    }

    @Test
    fun anythingElseFailsTheBuild() {
        listOf("1.0", "1.0.0-beta", "v1.0.0", "", "1.1000.0", "1.0.1000", "0.0.0", "2101.0.0").forEach { name ->
            assertFailsWith<IllegalArgumentException>(name) { AppVersion.code(name) }
        }
    }
}