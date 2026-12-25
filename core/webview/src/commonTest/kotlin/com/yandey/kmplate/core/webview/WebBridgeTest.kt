package com.yandey.kmplate.core.webview

import com.yandey.kmplate.core.common.report.UnexpectedFailures
import com.yandey.kmplate.core.testing.report.FakeCrashReporter
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import kotlin.test.AfterTest
import kotlin.test.Test

class WebBridgeTest {
    private val received = mutableListOf<FromTestPage>()
    private val sent = mutableListOf<String>()
    private val bridge = testBridge { received += it }

    @AfterTest
    fun tearDown() = UnexpectedFailures.sendTo(null)

    @Test
    fun aMessage_isReadByItsType_andUnknownFieldsAreIgnored() {
        bridge.receive("""{"type":"paid","orderId":"7","new":true}""", sent::add)
        bridge.receive("""{"type":"ready"}""", sent::add)

        received shouldBe listOf(FromTestPage.Paid("7"), FromTestPage.Ready)
    }

    @Test
    fun whatTheAppSends_waitsUntilThePageHasSpoken_inOrder() {
        bridge.send(ToTestPage.ShowName("Ada"))
        bridge.send(ToTestPage.ShowName("\"</script>"))
        sent.shouldBeEmpty()

        bridge.receive("""{"type":"ready"}""", sent::add)
        bridge.send(ToTestPage.ShowName("Grace"))

        sent shouldBe listOf("""{"type":"name","name":"Ada"}""", """{"type":"name","name":"\"</script>"}""", """{"type":"name","name":"Grace"}""")
    }

    @Test
    fun aNewPage_hasToSpeakFirst() {
        bridge.receive("""{"type":"ready"}""", sent::add)
        bridge.disconnect()
        bridge.send(ToTestPage.ShowName("Ada"))
        sent.shouldBeEmpty()

        bridge.receive("""{"type":"ready"}""", sent::add)
        sent.size shouldBe 1
    }

    @Test
    fun aMessageTheAppDoesntKnow_isDropped_andReportedWithoutItsText() {
        val crashReporter = FakeCrashReporter()
        UnexpectedFailures.sendTo(crashReporter)

        listOf("""{"type":"delete","secret":"hunter2"}""", """{"type":"paid","secret":"hunter2"}""", "hunter2", "", "[]").forEach { bridge.receive(it, sent::add) }

        received.shouldBeEmpty()
        crashReporter.exceptions.size shouldBe 5
        crashReporter.exceptions.forEach { it.stackTraceToString() shouldNotContain "hunter2" }
    }
}