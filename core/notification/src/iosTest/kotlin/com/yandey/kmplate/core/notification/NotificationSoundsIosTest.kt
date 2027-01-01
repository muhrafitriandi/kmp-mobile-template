package com.yandey.kmplate.core.notification

import com.yandey.kmplate.core.testing.report.unexpectedFailuresDuring
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.test.runTest
import platform.Foundation.NSBundle
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID
import platform.UserNotifications.UNNotificationSound
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

@OptIn(ExperimentalForeignApi::class)
class NotificationSoundsIosTest {
    private val files = NSFileManager.defaultManager
    private val folder = "${NSTemporaryDirectory()}${NSUUID().UUIDString}.bundle"
    private val bell = NotificationSound.Custom(BundledSound.REMINDER_BELL)

    @BeforeTest
    fun create() {
        files.createDirectoryAtPath(folder, withIntermediateDirectories = true, attributes = null, error = null)
    }

    @AfterTest
    fun delete() {
        files.removeItemAtPath(folder, error = null)
    }

    @Test
    fun theDefault_isThePhonesSound_andSilentIsNone() {
        NotificationSound.Default.toPlatform() shouldBe UNNotificationSound.defaultSound
        NotificationSound.Silent.toPlatform().shouldBeNull()
    }

    @Test
    fun aSoundInTheApp_isPlayedByItsName() = runTest {
        files.createFileAtPath("$folder/reminder_bell.wav", contents = null, attributes = null)
        val app = NSBundle.bundleWithPath(folder).shouldNotBeNull()

        unexpectedFailuresDuring { bell.toPlatform(app) shouldBe UNNotificationSound.soundNamed("reminder_bell.wav") }.shouldBeEmpty()
    }

    @Test
    fun aSoundThatIsMissing_isReported_andThePhonesOwnPlays() = runTest {
        val app = NSBundle.bundleWithPath(folder).shouldNotBeNull()

        unexpectedFailuresDuring { bell.toPlatform(app) shouldBe UNNotificationSound.defaultSound } shouldHaveSize 1
    }

    @Test
    fun aRequest_hasTheSoundOfItsTopic() {
        val silent = NotificationTopic("reminders", "Reminders", NotificationSound.Silent)

        AppNotification("1", "Title", "Text", silent, "app://1").toRequest(after = null).content.sound.shouldBeNull()
    }
}