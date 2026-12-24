package com.yandey.kmplate.architecture

import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import java.io.File
import kotlin.test.Test

/** HTTP without TLS stays off on both platforms (`docs/SECURITY.md`, MASVS-NETWORK). A library's manifest can't turn it on. */
class TransportSecurityTest {
    private val repoRoot = File("..").canonicalFile // the test runs in architecture-test/

    @Test
    fun android_refusesCleartextTraffic_alsoInDebugBuilds() {
        File(repoRoot, "androidApp/src/main/AndroidManifest.xml").readText() shouldContain "android:usesCleartextTraffic=\"false\""
        File(repoRoot, "androidApp/src/debug/res/xml/network_security_config.xml").readText() shouldNotContain "cleartextTrafficPermitted=\"true\""
    }

    @Test
    fun ios_keepsAppTransportSecurity() {
        File(repoRoot, "iosApp/iosApp/Info.plist").readText() shouldNotContain "NSAllows"
    }
}