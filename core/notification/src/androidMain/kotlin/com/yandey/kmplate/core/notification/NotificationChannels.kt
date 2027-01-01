package com.yandey.kmplate.core.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

/**
 * The topics as Android's channels (ADR 0047). An app can't change the sound of a channel, so a new version of a topic is a
 * new channel, which takes the place of the one before unless the user changed that one.
 */
@Factory
internal class NotificationChannels(@Provided context: Context) {
    private val appContext = context.applicationContext
    private val manager = appContext.notificationManager

    fun isOff(topic: NotificationTopic): Boolean = newest(topic)?.importance == NotificationManager.IMPORTANCE_NONE

    /** The id of the channel to show [topic] in. */
    fun idFor(topic: NotificationTopic): String {
        val newest = newest(topic)
        // Newer than the topic: a notification that an older release scheduled.
        val stays = newest != null && (versionOf(newest, topic) >= topic.version || newest.isChangedByTheUser())
        val channel = if (newest != null && stays) newest.apply { name = topic.name } else created(topic, newest)
        manager.createNotificationChannel(channel) // also when it exists: its name follows the app's language
        if (newest != null && !stays) manager.deleteNotificationChannel(newest.id)
        return channel.id
    }

    private fun newest(topic: NotificationTopic): NotificationChannel? = manager.notificationChannels.filter { versionOf(it, topic) > 0 }.maxByOrNull { versionOf(it, topic) }

    /** 0 for a channel of another topic. */
    private fun versionOf(channel: NotificationChannel, topic: NotificationTopic): Int =
        if (channel.id == topic.id) 1 else channel.id.substringAfter(topic.id + VERSION, missingDelimiterValue = "").toIntOrNull() ?: 0

    private fun created(topic: NotificationTopic, earlier: NotificationChannel?): NotificationChannel {
        val id = if (topic.version == 1) topic.id else topic.id + VERSION + topic.version
        return NotificationChannel(id, topic.name, IMPORTANCE).apply {
            setSound(topic.sound.uri(appContext), SOUND_ATTRIBUTES)
            if (earlier != null) {
                enableVibration(earlier.shouldVibrate())
                setShowBadge(earlier.canShowBadge())
            }
        }
    }

    /** Before Android 11 nothing says whether the user chose the sound. */
    private fun NotificationChannel.isChangedByTheUser(): Boolean = importance != IMPORTANCE || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && hasUserSetSound())

    private companion object {
        const val VERSION = "@"
        const val IMPORTANCE = NotificationManager.IMPORTANCE_DEFAULT
        val SOUND_ATTRIBUTES: AudioAttributes = AudioAttributes.Builder().setUsage(
            AudioAttributes.USAGE_NOTIFICATION,
        ).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    }
}