package com.yandey.kmplate.core.notification

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/** What the notifications of a topic sound like. The phone has the last word: its silent mode, Do Not Disturb and the user's settings. */
@Serializable(with = NotificationSoundSerializer::class)
sealed interface NotificationSound {
    /** The phone's own sound. */
    data object Default : NotificationSound

    /** Shown without a sound. */
    data object Silent : NotificationSound

    /**
     * A sound of this app.
     *
     * @property sound Which one.
     */
    data class Custom(val sound: BundledSound) : NotificationSound
}

/**
 * The sounds the app ships. Each is a PCM WAV file of less than 30 seconds (longer, and iOS plays its own sound), named like
 * its entry in lowercase, in `src/androidMain/res/raw`. The iOS app takes the same folder; `NotificationSoundsTest` checks the files.
 */
enum class BundledSound {
    /** Two soft strokes of a bell. */
    REMINDER_BELL,
}

/** A name, so a waiting notification whose sound a later release no longer has still shows, with the phone's own sound. */
internal object NotificationSoundSerializer : KSerializer<NotificationSound> {
    private const val DEFAULT = "default"
    private const val SILENT = "silent"

    override val descriptor = PrimitiveSerialDescriptor("com.yandey.kmplate.core.notification.NotificationSound", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: NotificationSound) = encoder.encodeString(
        when (value) {
            NotificationSound.Default -> DEFAULT
            NotificationSound.Silent -> SILENT
            is NotificationSound.Custom -> value.sound.name
        },
    )

    override fun deserialize(decoder: Decoder): NotificationSound {
        val name = decoder.decodeString()
        return if (name == SILENT) NotificationSound.Silent else BundledSound.entries.find { it.name == name }?.let(NotificationSound::Custom) ?: NotificationSound.Default
    }
}