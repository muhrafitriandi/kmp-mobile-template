package com.yandey.kmplate.architecture

import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import java.io.File
import kotlin.test.Test

/** The Kotlin and the Swift half of the iOS crash reports are versioned in two places (ADR 0051). */
class CrashReportingTest {
    private val repoRoot = File("..").canonicalFile // the test runs in architecture-test/
    private val resolved = File(repoRoot, "$PROJECT/project.xcworkspace/xcshareddata/swiftpm/Package.resolved").readText()

    @Test
    fun theKotlinAndTheSwiftHalfOfNSExceptionKt_haveTheSameVersion() {
        val kotlin = checkNotNull(Regex("""(?m)^nsexception-kt = "(.+)"""").find(File(repoRoot, "gradle/libs.versions.toml").readText())).groupValues[1]

        xcodeVersions().getValue("NSExceptionKt") shouldBe "$kotlin-spm-crashlytics"
    }

    @Test
    fun theLockedSwiftPackages_areTheOnesTheXcodeProjectAsksFor() {
        xcodeVersions().values.forEach { resolved shouldContain """"version" : "$it"""" }
    }

    /** Version by repository name. */
    private fun xcodeVersions(): Map<String, String> = PACKAGE.findAll(File(repoRoot, "$PROJECT/project.pbxproj").readText())
        .associate { it.groupValues[1] to it.groupValues[2] }

    private companion object {
        const val PROJECT = "iosApp/iosApp.xcodeproj"
        val PACKAGE = Regex("""repositoryURL = "https://github\.com/[^/]+/([^"]+)\.git";\s+requirement = \{\s+kind = exactVersion;\s+version = "?([^";]+)"?;""")
    }
}