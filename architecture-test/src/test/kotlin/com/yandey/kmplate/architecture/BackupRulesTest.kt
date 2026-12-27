package com.yandey.kmplate.architecture

import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.collections.shouldNotBeEmpty
import java.io.File
import kotlin.test.Test

/**
 * No Android backup takes a file along whose Keystore key stays on the old device: a restored one could never be read. Nor
 * the drafts of temporary stores, which would come back from another time (ADR 0044).
 */
class BackupRulesTest {
    private val repoRoot = File("..").canonicalFile // the test runs in architecture-test/
    private val rules = File(repoRoot, "androidApp/src/main/res/xml")

    private val keystoreFiles = File(repoRoot, "core/security/src/androidMain/kotlin")
        .walkTopDown().single { it.name == "KeystoreCipher.kt" }.readText()
        .let { PREFERENCES_NAME.findAll(it) }.map { "${it.groupValues[1]}.xml" }.toList()

    private val temporaryFolder = File(repoRoot, "core/datastore/src/commonMain/kotlin")
        .walkTopDown().single { it.name == "DataStoreFactory.kt" }.readText()
        .let { TEMPORARY_FOLDER.find(it)!!.groupValues[1] }

    private val backups by lazy {
        val extraction = File(rules, "data_extraction_rules.xml").readText()
        listOf(File(rules, "backup_rules.xml").readText(), extraction.substringBefore("</cloud-backup>"), extraction.substringAfter("<device-transfer>"))
    }

    @Test
    fun filesWithAKeystoreKey_areInNoBackup() {
        keystoreFiles.shouldNotBeEmpty()
        backups.forEach { excludedIn(it, domain = "sharedpref") shouldContainAll keystoreFiles }
    }

    @Test
    fun temporaryFiles_areInNoBackup() {
        backups.forEach { excludedIn(it, domain = "file") shouldContain temporaryFolder }
    }

    private fun excludedIn(xml: String, domain: String): List<String> = Regex("""<exclude domain="$domain" path="([^"]+)" />""").findAll(xml).map { it.groupValues[1] }.toList()

    private companion object {
        val PREFERENCES_NAME = Regex("""const val \w+ = "(kmplate_\w+)"""")
        val TEMPORARY_FOLDER = Regex("""const val TEMPORARY_FOLDER: String = "(\w+)"""")
    }
}