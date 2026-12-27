package com.yandey.kmplate.architecture

import io.kotest.matchers.collections.shouldContain
import java.io.File
import kotlin.test.Test

/** The nightly emulator tests run on the oldest Android version the app supports and on the one it is built for. */
class AndroidVersionsTest {
    private val repoRoot = File("..").canonicalFile // the test runs in architecture-test/
    private val catalog = File(repoRoot, "gradle/libs.versions.toml").readText()

    @Test
    fun theNightlyEmulatorTests_runOnTheOldestAndTheNewestSupportedVersion() {
        val workflow = File(repoRoot, ".github/workflows/android-device.yml").readText()
        val nightly = checkNotNull(Regex("""api-level: \$.*\|\| '\[(.+)]'""").find(workflow)).groupValues[1]
        // Since Android 17 an image is named after the minor version too: "37.0".
        val apiLevels = nightly.split(",").map { it.trim(' ', '"').substringBefore('.') }

        apiLevels shouldContain version("project-min-sdk")
        apiLevels shouldContain version("project-target-sdk")
    }

    private fun version(key: String): String = checkNotNull(Regex("""(?m)^$key = "(\d+)"""").find(catalog)).groupValues[1]
}