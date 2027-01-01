package com.yandey.kmplate.core.notification

import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.testing.storage.testAppDirectories
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import platform.UserNotifications.UNNotificationAttachment
import kotlin.io.encoding.Base64
import kotlin.test.Test
import kotlin.time.Duration.Companion.minutes

class NotificationPictureTest {
    /** Without an extension, as a downloaded or picked file is. */
    private val path = Path(testAppDirectories().cache, "1767225600000_ab12")

    private fun picture(content: ByteArray, mimeType: String = "image/png"): LocalFile {
        SystemFileSystem.createDirectories(path.parent!!)
        SystemFileSystem.sink(path).buffered().use { it.write(content) }
        return LocalFile(path.toString(), "dot.png", mimeType, content.size.toLong())
    }

    @Test
    fun aPicture_isAttachedAsACopy_whichIsDeletedAfterwards() = runTest {
        var copy: String? = null

        picture(PIXEL).attached { attachment ->
            copy = attachment.shouldNotBeNull().URL.path
            val reminder = AppNotification("article-7", "Starship", "Read it now", NotificationTopic("reminders", "Reminders"), link = "app://articles/7")
            reminder.toRequest(after = 2.minutes, attachment).content.attachments.map { (it as UNNotificationAttachment).URL.path } shouldBe listOf(copy)
        }

        SystemFileSystem.exists(Path(copy.shouldNotBeNull())) shouldBe false
        SystemFileSystem.exists(path) shouldBe true
    }

    @Test
    fun whatIOSCantShow_isNoPicture() = runTest {
        picture(PIXEL).copy(path = "$path-missing").attached { it.shouldBeNull() }
        picture(PIXEL, mimeType = "application/octet-stream").attached { it.shouldBeNull() }
    }

    private companion object {
        /** A PNG of one pixel. */
        val PIXEL = Base64.decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==")
    }
}