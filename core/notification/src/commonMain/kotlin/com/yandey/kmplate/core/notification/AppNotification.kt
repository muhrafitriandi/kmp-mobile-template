package com.yandey.kmplate.core.notification

import com.yandey.kmplate.core.common.file.LocalFile
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

/**
 * A notification of this app. Its texts are already in the user's language, because they may show when the app isn't
 * running. They also show on the lock screen: never a secret.
 *
 * @property id Its name: another one with the same id takes its place, shown or scheduled.
 * @property title The first line.
 * @property text What happened, in a sentence.
 * @property topic The kind of notification, which the user can turn off.
 * @property link The deep link a tap opens (kmp-navigation, "Deep links"), also when the app was closed.
 * @property image A picture on the device, as `FileDownloads` and `PickedFiles` deliver it: small beside the texts, large when
 * the user opens the notification. A JPEG or PNG of up to 10 MB works on both platforms. The module keeps a copy until the
 * notification shows; without a readable picture it shows the texts alone. It is on the lock screen too: never a private one.
 * @property actions Its buttons, at most three, in order of importance.
 */
@Serializable
data class AppNotification(
    val id: String,
    val title: String,
    val text: String,
    val topic: NotificationTopic,
    val link: String,
    // Android finds its copy by the id, so the waiting task needs no path.
    @Transient val image: LocalFile? = null,
    val actions: List<NotificationAction> = emptyList(),
) {
    init {
        require(actions.size <= MAX_ACTIONS) { "Notification $id has ${actions.size} actions: Android shows $MAX_ACTIONS" }
    }
}

/**
 * A kind of notification. Android lists every topic in the app's settings, where the user turns it off or makes it silent.
 * iOS groups the shown notifications by it.
 *
 * @property id Stable: a new one is a new topic, and the user's choice for the old one is lost.
 * @property name What the user reads in Android's settings.
 */
@Serializable
data class NotificationTopic(
    val id: String,
    val name: String,
)

private const val MAX_ACTIONS = 3