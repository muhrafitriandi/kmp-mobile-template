package com.yandey.kmplate.core.notification

import com.yandey.kmplate.core.common.report.UnexpectedFailures
import platform.Foundation.NSBundle
import platform.UserNotifications.UNNotificationSound

/** What iOS plays; null is silence. A file that isn't in [app] is reported, and the phone's own sound plays. */
internal fun NotificationSound.toPlatform(app: NSBundle = NSBundle.mainBundle): UNNotificationSound? = when (this) {
    NotificationSound.Default -> UNNotificationSound.defaultSound

    NotificationSound.Silent -> null

    is NotificationSound.Custom -> if (app.pathForResource(sound.file, ofType = null) != null) {
        UNNotificationSound.soundNamed(sound.file)
    } else {
        UnexpectedFailures.report(IllegalStateException("The app has no sound ${sound.file}"))
        UNNotificationSound.defaultSound
    }
}

internal val BundledSound.file: String get() = "${name.lowercase()}.wav"