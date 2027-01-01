package com.yandey.kmplate.core.notification

import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import com.yandey.kmplate.core.common.coroutines.ApplicationScope
import com.yandey.kmplate.core.common.report.UnexpectedFailures
import com.yandey.kmplate.core.common.startup.Preload
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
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
import kotlin.time.Duration.Companion.seconds

/** Opens the deep link of a tapped notification and runs its buttons. On Android a tap is an intent, like any other link. */
@Single
class NotificationTaps internal constructor(
    // Built on the first tap: the features behind the handlers are not needed for the app to start.
    private val actions: Lazy<NotificationActions>,
    private val preloads: List<Preload>,
    private val scope: ApplicationScope,
    private val dispatchers: AppDispatchers,
) {
    // iOS doesn't keep its delegate alive.
    private var delegate: TapDelegate? = null

    /** Call it before the app has finished launching, or the tap that started the app is lost. */
    fun start(onLink: (String) -> Unit) {
        delegate = TapDelegate(onLink, ::run).also { notificationCenter()?.setDelegate(it) }
    }

    /** iOS started the app for this, without a screen, and stops it again after [onDone] or about half a minute. */
    internal fun run(tapped: TappedAction, onDone: () -> Unit) {
        // A bug in a handler is reported and doesn't end the app.
        scope.launch(CoroutineExceptionHandler { _, bug -> UnexpectedFailures.report(bug) }) {
            try {
                withTimeoutOrNull(LIMIT) {
                    preloads.forEach { it.await() } // the user's language is set before the work, as for a background task
                    actions.value.run(tapped)
                } ?: UnexpectedFailures.report(IllegalStateException("The notification action ${tapped.action.handler} took longer than $LIMIT"))
            } finally {
                withContext(NonCancellable + dispatchers.main) { onDone() }
            }
        }
    }

    private companion object {
        /** As long as Android gives it (`TaskBudget.Short`). */
        val LIMIT = 20.seconds
    }
}

private class TapDelegate(
    private val onLink: (String) -> Unit,
    private val onRun: (TappedAction, onDone: () -> Unit) -> Unit,
) : NSObject(),
    UNUserNotificationCenterDelegateProtocol {
    override fun userNotificationCenter(
        center: UNUserNotificationCenter,
        didReceiveNotificationResponse: UNNotificationResponse,
        withCompletionHandler: () -> Unit,
    ) {
        when (val tap = tapOf(didReceiveNotificationResponse.notification.request.content.userInfo, didReceiveNotificationResponse.actionIdentifier)) {
            is Tap.Link -> {
                onLink(tap.link)
                withCompletionHandler()
            }

            is Tap.Run -> onRun(tap.tapped, withCompletionHandler)

            null -> withCompletionHandler()
        }
    }

    /** Without this, iOS shows nothing while the app is open. */
    override fun userNotificationCenter(
        center: UNUserNotificationCenter,
        willPresentNotification: UNNotification,
        withCompletionHandler: (UNNotificationPresentationOptions) -> Unit,
    ) = withCompletionHandler(UNNotificationPresentationOptionBanner or UNNotificationPresentationOptionList or UNNotificationPresentationOptionSound)
}

/** What the user tapped: a button, or the notification itself. */
internal sealed interface Tap {
    data class Link(val link: String) : Tap

    data class Run(val tapped: TappedAction) : Tap
}

/** [button] is a position in the notification's actions, or iOS' own name for a tap on the notification. */
internal fun tapOf(userInfo: Map<Any?, *>, button: String): Tap? {
    val onNotification = (userInfo[LINK] as? String)?.let(Tap::Link)
    val position = button.toIntOrNull() ?: return onNotification
    val notification = (userInfo[NOTIFICATION] as? String)?.let(AppNotification.serializer()::restore)
    return when (val action = notification?.actions?.getOrNull(position)) {
        is NotificationAction.Run -> Tap.Run(TappedAction(notification, action))
        is NotificationAction.Open -> Tap.Link(action.link)
        null -> onNotification
    }
}

/** Null outside an installed app: iOS ends a process without one, such as a test, that asks for it. */
internal fun notificationCenter(): UNUserNotificationCenter? = if (NSBundle.mainBundle.bundlePath.endsWith(".app")) UNUserNotificationCenter.currentNotificationCenter() else null