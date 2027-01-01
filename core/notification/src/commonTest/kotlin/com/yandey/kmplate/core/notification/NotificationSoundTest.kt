package com.yandey.kmplate.core.notification

import io.kotest.matchers.shouldBe
import kotlin.test.Test

class NotificationSoundTest {
    private val serializer = NotificationTopic.serializer()
    private val topic = NotificationTopic("reminders", "Reminders")

    @Test
    fun everySound_comesBackAsItWasKept() {
        (listOf(NotificationSound.Default, NotificationSound.Silent) + BundledSound.entries.map(NotificationSound::Custom)).forEach { sound ->
            serializer.restore(serializer.store(topic.copy(sound = sound, version = 2))) shouldBe topic.copy(sound = sound, version = 2)
        }
    }

    @Test
    fun aTopicOfAnEarlierRelease_andASoundThatIsGone_haveThePhonesOwn() {
        serializer.restore("""{"id":"reminders","name":"Reminders"}""") shouldBe topic
        serializer.restore("""{"id":"reminders","name":"Reminders","sound":"OLD_HORN"}""") shouldBe topic
    }
}