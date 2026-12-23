package com.yandey.kmplate.core.security.integrity

import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import java.io.File
import kotlin.test.Test

class HarmfulAppsTest {
    @Test
    fun theManifestQueriesExactlyTheListedApps_orAndroidSaysNoneIsInstalled() {
        // Host tests run in the module's directory.
        val manifest = File("src/androidMain/AndroidManifest.xml").readText()

        val queried = Regex("""<package android:name="([^"]+)"""").findAll(manifest).map { it.groupValues[1] }.toList()

        queried shouldContainExactlyInAnyOrder HarmfulApps.PACKAGES
    }
}