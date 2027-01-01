package com.yandey.kmplate.core.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.provider.Settings
import androidx.test.platform.app.InstrumentationRegistry
import com.yandey.kmplate.core.common.result.Result
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/** A channel of an earlier release, or one the user changed, is made with Android's own API. */
class NotificationChannelsTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val manager = context.notificationManager
    private val channels = NotificationChannels(context)

    // An id of its own per test: Android gives a deleted channel its old settings back.
    private val id = "topic-${System.nanoTime()}"
    private val plain = NotificationTopic(id, "Reminders")
    private val bell = plain.copy(sound = NotificationSound.Custom(BundledSound.REMINDER_BELL))

    @BeforeTest
    fun allow() = allowNotifications()

    @AfterTest
    fun delete() = ids().forEach(manager::deleteNotificationChannel)

    private fun ids() = manager.notificationChannels.map { it.id }.filter { it.startsWith(id) }

    private fun channel(channelId: String) = manager.getNotificationChannel(channelId).shouldNotBeNull()

    private fun made(
        importance: Int,
        adjust: NotificationChannel.() -> Unit = {
        },
    ) = manager.createNotificationChannel(NotificationChannel(id, "Reminders", importance).apply(adjust))

    @Test
    fun eachSound_isTheChannelsSound() {
        channel(channels.idFor(plain)).sound shouldBe Settings.System.DEFAULT_NOTIFICATION_URI
        channel(channels.idFor(bell.copy(id = "$id-bell"))).sound.toString() shouldBe "android.resource://${context.packageName}/raw/reminder_bell"
        channel(channels.idFor(plain.copy(id = "$id-silent", sound = NotificationSound.Silent))).sound.shouldBeNull()
    }

    @Test
    fun aNewSoundAlone_makesNoNewChannel_andANewNameIsTaken() {
        channels.idFor(plain)

        channels.idFor(bell.copy(name = "Pengingat")) shouldBe id

        ids() shouldContainExactly listOf(id)
        channel(id).name shouldBe "Pengingat"
        channel(id).sound shouldBe Settings.System.DEFAULT_NOTIFICATION_URI
    }

    @Test
    fun aNewVersion_takesThePlace_andKeepsVibrationAndBadge() {
        made(NotificationManager.IMPORTANCE_DEFAULT) {
            enableVibration(true)
            setShowBadge(false)
        }

        val next = channel(channels.idFor(bell.copy(version = 2)))

        ids() shouldContainExactly listOf("$id@2")
        next.sound.lastPathSegment shouldBe "reminder_bell"
        next.shouldVibrate() shouldBe true
        next.canShowBadge() shouldBe false
    }

    @Test
    fun aChannelTheUserChanged_staysAsItIs() {
        made(NotificationManager.IMPORTANCE_LOW)

        channels.idFor(bell.copy(version = 2)) shouldBe id

        ids() shouldContainExactly listOf(id)
        channel(id).importance shouldBe NotificationManager.IMPORTANCE_LOW
    }

    @Test
    fun aTopicThatIsOff_staysOff_inANewVersion() {
        made(NotificationManager.IMPORTANCE_NONE)
        val reminder = AppNotification("1", "Title", "Text", bell.copy(version = 2), "app://1")

        NotificationTray(context, channels).show(reminder, picture = null) shouldBe Result.Failure(NotificationError.NotAllowed)

        ids() shouldContainExactly listOf(id)
    }

    @Test
    fun whatAnOlderReleaseScheduled_usesTheNewerChannel() {
        channels.idFor(bell.copy(version = 3)) shouldBe "$id@3"

        channels.idFor(plain) shouldBe "$id@3"

        ids() shouldContainExactly listOf("$id@3")
    }
}