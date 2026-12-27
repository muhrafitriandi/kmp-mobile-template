package com.yandey.kmplate.core.notification

import org.koin.core.annotation.Single
import platform.Foundation.NSBundle
import platform.UserNotifications.UNNotification
import platform.UserNotifications.UNNotificationPresentationOptionBanner
import platform.UserNotifications.UNNotificationPresentationOptionList
import platform.UserNotifications.UNNotificationPresentationOptionSound
import platform.UserNotifications.UNNotificationPresentationOptions
import platform.UserNotifications.UNNotificationResponse
import platform.UserNotifications.UNUserNotificationCenter
import platform.UserNotifications.UNUserNotificationCenterDelegateProtocol
import platform.darwin.NSObject

/** Opens the deep link of a tapped notification. On Android the tap is an intent, like any other link. */
@Single
class NotificationTaps {
    // iOS doesn't keep its delegate alive.
    private var delegate: TapDelegate? = null

    /** Call it before the app has finished launching, or the tap that started the app is lost. */
    fun start(onLink: (String) -> Unit) {
        delegate = TapDelegate(onLink).also { notificationCenter()?.setDelegate(it) }
    }
}

private class TapDelegate(private val onLink: (String) -> Unit) :
    NSObject(),
    UNUserNotificationCenterDelegateProtocol {
    override fun userNotificationCenter(
        center: UNUserNotificationCenter,
        didReceiveNotificationResponse: UNNotificationResponse,
        withCompletionHandler: () -> Unit,
    ) {
        (didReceiveNotificationResponse.notification.request.content.userInfo[LINK] as? String)?.let(onLink)
        withCompletionHandler()
    }

    /** Without this, iOS shows nothing while the app is open. */
    override fun userNotificationCenter(
        center: UNUserNotificationCenter,
        willPresentNotification: UNNotification,
        withCompletionHandler: (UNNotificationPresentationOptions) -> Unit,
    ) = withCompletionHandler(UNNotificationPresentationOptionBanner or UNNotificationPresentationOptionList or UNNotificationPresentationOptionSound)
}

/** Null outside an installed app: iOS ends a process without one, such as a test, that asks for it. */
internal fun notificationCenter(): UNUserNotificationCenter? = if (NSBundle.mainBundle.bundlePath.endsWith(".app")) UNUserNotificationCenter.currentNotificationCenter() else null