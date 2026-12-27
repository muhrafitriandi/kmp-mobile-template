package com.yandey.kmplate.core.notification

import kotlinx.serialization.Serializable

/**
 * A notification of this app. Its texts are already in the user's language, because they may show when the app isn't
 * running. They also show on the lock screen: never a secret.
 *
 * @property id Its name: another one with the same id takes its place, shown or scheduled.
 * @property title The first line.
 * @property text What happened, in a sentence.
 * @property topic The kind of notification, which the user can turn off.
 * @property link The deep link a tap opens (kmp-navigation, "Deep links"), also when the app was closed.
 */
@Serializable
data class AppNotification(
    val id: String,
    val title: String,
    val text: String,
    val topic: NotificationTopic,
    val link: String,
)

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