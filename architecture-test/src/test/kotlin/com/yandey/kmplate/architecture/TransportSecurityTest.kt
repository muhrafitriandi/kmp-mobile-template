package com.yandey.kmplate.architecture

import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import org.w3c.dom.Element
import org.xml.sax.InputSource
import java.io.File
import java.io.StringReader
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test

/**
 * Both apps refuse cleartext HTTP in every environment and build type (kmp-network, "Transport security"; docs/SECURITY.md).
 * Android: the app's network security config, in main and in every build-type copy, refuses cleartext for every host, and
 * no manifest turns it back on. iOS: App Transport Security keeps its defaults (HTTPS only), so `Info.plist` has no key
 * that allows HTTP. The build checks the third part: every env URL is https:// (`EnvironmentConfigResolver`).
 */
class TransportSecurityTest {
    private val repoRoot = File("..").canonicalFile // the test runs in architecture-test/

    private val sourceFiles: List<File> by lazy {
        repoRoot.walkTopDown()
            .onEnter { it.name != BUILD_DIRECTORY && !it.name.startsWith(".") }
            .filter { it.isFile }
            .toList()
    }

    @Test
    fun androidApp_refusesCleartext_inItsManifest() {
        val application = parse(File(repoRoot, APP_MANIFEST)).getElementsByTagName("application").item(0) as Element

        withClue(APP_MANIFEST) {
            application.getAttribute("android:usesCleartextTraffic") shouldBe "false"
            application.getAttribute("android:networkSecurityConfig") shouldBe "@xml/$NETWORK_SECURITY_CONFIG"
        }
    }

    @Test
    fun everyNetworkSecurityConfig_refusesCleartext_forEveryHost() {
        val configs = sourceFiles.filter { it.name == "$NETWORK_SECURITY_CONFIG.xml" && it.parentFile.name == "xml" }
        val appConfigs = configs.filter { it.relativeTo(repoRoot).invariantSeparatorsPath.startsWith("androidApp/src/") }

        val problems = buildList {
            if (appConfigs.none { it.parentFile.parentFile.parentFile.name == "main" }) add("androidApp/src/main/res/xml/$NETWORK_SECURITY_CONFIG.xml is missing")
            configs.forEach { file ->
                val where = file.relativeTo(repoRoot).invariantSeparatorsPath
                val root = parse(file)
                val baseConfig = root.getElementsByTagName("base-config").item(0) as Element?
                if (baseConfig?.getAttribute(CLEARTEXT_PERMITTED) != "false") add("$where: <base-config $CLEARTEXT_PERMITTED=\"false\"> is missing")
                root.elements().filter { it.getAttribute(CLEARTEXT_PERMITTED) == "true" }.forEach { add("$where: <${it.tagName}> permits cleartext") }
            }
        }

        problems.shouldBeEmpty()
    }

    @Test
    fun noManifest_turnsCleartextBackOn() {
        val problems = sourceFiles
            .filter { it.name == "AndroidManifest.xml" }
            .filter { manifest -> parse(manifest).elements().any { it.getAttribute("android:usesCleartextTraffic") == "true" } }
            .map { "${it.relativeTo(repoRoot).invariantSeparatorsPath} sets android:usesCleartextTraffic=\"true\"" }

        problems.shouldBeEmpty()
    }

    @Test
    fun iosInfoPlist_hasNoAppTransportSecurityException() {
        val problems = sourceFiles
            .filter { it.extension == "plist" && it.relativeTo(repoRoot).invariantSeparatorsPath.startsWith("iosApp/") }
            .flatMap { plist ->
                val keys = parse(plist).elements().filter { it.tagName == "key" }.map { it.textContent.trim() }
                keys.filter { it in ATS_CLEARTEXT_KEYS }.map { "${plist.relativeTo(repoRoot).invariantSeparatorsPath} allows HTTP: $it" }
            }

        problems.shouldBeEmpty()
    }

    private fun parse(file: File): Element = DocumentBuilderFactory.newInstance()
        .apply { isNamespaceAware = false }
        .newDocumentBuilder()
        .apply { setEntityResolver { _, _ -> InputSource(StringReader("")) } } // plist DTD: no download
        .parse(file)
        .documentElement

    private fun Element.elements(): List<Element> {
        val nodes = getElementsByTagName("*")
        return listOf(this) + (0 until nodes.length).map { nodes.item(it) as Element }
    }

    private companion object {
        const val APP_MANIFEST = "androidApp/src/main/AndroidManifest.xml"
        const val NETWORK_SECURITY_CONFIG = "network_security_config"
        const val CLEARTEXT_PERMITTED = "cleartextTrafficPermitted"
        const val BUILD_DIRECTORY = "build"

        /** The App Transport Security keys that let an app load over HTTP (Apple, "NSAppTransportSecurity"). */
        val ATS_CLEARTEXT_KEYS = setOf(
            "NSAllowsArbitraryLoads",
            "NSAllowsArbitraryLoadsForMedia",
            "NSAllowsArbitraryLoadsInWebContent",
            "NSAllowsLocalNetworking",
            "NSExceptionAllowsInsecureHTTPLoads",
            "NSTemporaryExceptionAllowsInsecureHTTPLoads",
            "NSThirdPartyExceptionAllowsInsecureHTTPLoads",
        )
    }
}