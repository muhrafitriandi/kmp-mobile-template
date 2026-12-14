package com.yandey.kmplate.architecture

import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainAll
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test

/**
 * The Android platform rows of docs/SECURITY.md (MASVS-PLATFORM, MASVS-STORAGE): only the launcher activity is exported,
 * no manifest makes the app debuggable, and backups leave out the SecureStore file (its Keystore key is never backed up,
 * so restored values could not be decrypted) and the Room cache.
 */
class PlatformSecurityTest {
    private val repoRoot = File("..").canonicalFile // the test runs in architecture-test/

    private val manifests: List<File> by lazy {
        repoRoot.walkTopDown()
            .onEnter { it.name != BUILD_DIRECTORY && !it.name.startsWith(".") }
            .filter { it.name == "AndroidManifest.xml" }
            .toList()
    }

    @Test
    fun manifests_areFound() {
        withClue("no AndroidManifest.xml under $repoRoot") { manifests.map { it.relativeTo(repoRoot).invariantSeparatorsPath } shouldContainAll listOf(APP_MANIFEST) }
    }

    @Test
    fun onlyTheLauncherActivity_isExported() {
        val problems = manifests.flatMap { manifest ->
            parse(manifest).elements()
                .filter { it.tagName in COMPONENTS && it.getAttribute("android:exported") == "true" }
                .filterNot { it.tagName == "activity" && it.isLauncher() }
                .map { "${manifest.relativeTo(repoRoot).invariantSeparatorsPath}: <${it.tagName} ${it.getAttribute("android:name")}> is exported" }
        }

        problems.shouldBeEmpty()
    }

    @Test
    fun noManifest_makesTheAppDebuggable() {
        val problems = manifests
            .filter { manifest -> parse(manifest).elements().any { it.hasAttribute("android:debuggable") } }
            .map { "${it.relativeTo(repoRoot).invariantSeparatorsPath} sets android:debuggable; the build type decides it" }

        problems.shouldBeEmpty()
    }

    @Test
    fun backups_leaveOutTheSecureStore_andTheDatabase() {
        val secureStoreFile = constant(SECURE_STORE_SOURCE, "PREFERENCES_FILE") + ".xml"
        val database = constant(DATABASE_SOURCE, "APP_DATABASE")
        val expected = setOf("sharedpref" to secureStoreFile) + DATABASE_SUFFIXES.map { "database" to database + it }

        val sections = listOf(BACKUP_RULES to "full-backup-content") + listOf("cloud-backup", "device-transfer").map { DATA_EXTRACTION_RULES to it }
        val problems = sections.flatMap { (path, section) ->
            val root = parse(File(repoRoot, path))
            val block = if (root.tagName == section) root else root.getElementsByTagName(section).item(0) as Element?
            val excluded = block?.elements()?.filter { it.tagName == "exclude" }?.map { it.getAttribute("domain") to it.getAttribute("path") }.orEmpty().toSet()
            (expected - excluded).map { (domain, file) -> "$path <$section> doesn't exclude $domain/$file" }
        }

        problems.shouldBeEmpty()
    }

    private fun Element.isLauncher(): Boolean = elements().any { it.tagName == "category" && it.getAttribute("android:name") == LAUNCHER }

    /** A `const val NAME = "value"` read from source, so a renamed file or database can't drift from the backup rules. */
    private fun constant(source: String, name: String): String {
        val text = File(repoRoot, source).readText()
        return checkNotNull(Regex("""const val $name(?:: String)? = "([^"]+)"""").find(text)) { "no const val $name in $source" }.groupValues[1]
    }

    private fun parse(file: File): Element = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement

    private fun Element.elements(): List<Element> {
        val nodes = getElementsByTagName("*")
        return listOf(this) + (0 until nodes.length).map { nodes.item(it) as Element }
    }

    private companion object {
        const val APP_MANIFEST = "androidApp/src/main/AndroidManifest.xml"
        const val BACKUP_RULES = "androidApp/src/main/res/xml/backup_rules.xml"
        const val DATA_EXTRACTION_RULES = "androidApp/src/main/res/xml/data_extraction_rules.xml"
        const val SECURE_STORE_SOURCE = "core/security/src/androidMain/kotlin/com/yandey/kmplate/core/security/KeystoreCipher.kt"
        const val DATABASE_SOURCE = "core/database/src/commonMain/kotlin/com/yandey/kmplate/core/database/DatabaseBuilder.kt"
        const val LAUNCHER = "android.intent.category.LAUNCHER"
        const val BUILD_DIRECTORY = "build"
        val COMPONENTS = setOf("activity", "activity-alias", "service", "receiver", "provider")
        val DATABASE_SUFFIXES = listOf("", "-shm", "-wal", "-journal")
    }
}