package com.yandey.kmplate.architecture

import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.collections.shouldNotBeEmpty
import java.io.File
import kotlin.test.Test

/** No Android backup takes a file along whose Keystore key stays on the old device: a restored one could never be read. */
class BackupRulesTest {
    private val repoRoot = File("..").canonicalFile // the test runs in architecture-test/
    private val rules = File(repoRoot, "androidApp/src/main/res/xml")

    private val keystoreFiles = File(repoRoot, "core/security/src/androidMain/kotlin")
        .walkTopDown().single { it.name == "KeystoreCipher.kt" }.readText()
        .let { PREFERENCES_NAME.findAll(it) }.map { "${it.groupValues[1]}.xml" }.toList()

    @Test
    fun filesWithAKeystoreKey_areInNoBackup() {
        keystoreFiles.shouldNotBeEmpty()
        val extraction = File(rules, "data_extraction_rules.xml").readText()

        excludedIn(File(rules, "backup_rules.xml").readText()) shouldContainAll keystoreFiles
        excludedIn(extraction.substringBefore("</cloud-backup>")) shouldContainAll keystoreFiles
        excludedIn(extraction.substringAfter("<device-transfer>")) shouldContainAll keystoreFiles
    }

    private fun excludedIn(xml: String): List<String> = EXCLUDED_PREFERENCES.findAll(xml).map { it.groupValues[1] }.toList()

    private companion object {
        val PREFERENCES_NAME = Regex("""const val \w+ = "(kmplate_\w+)"""")
        val EXCLUDED_PREFERENCES = Regex("""<exclude domain="sharedpref" path="([^"]+)" />""")
    }
}