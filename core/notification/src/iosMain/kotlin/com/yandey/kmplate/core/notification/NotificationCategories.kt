package com.yandey.kmplate.core.notification

import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.koin.core.annotation.Single
import platform.UserNotifications.UNNotificationAction
import platform.UserNotifications.UNNotificationActionOptionAuthenticationRequired
import platform.UserNotifications.UNNotificationActionOptionForeground
import platform.UserNotifications.UNNotificationActionOptionNone
import platform.UserNotifications.UNNotificationCategory
import platform.UserNotifications.UNNotificationCategoryOptionNone
import platform.UserNotifications.UNUserNotificationCenter
import kotlin.coroutines.resume

/** iOS knows buttons only by name: each set of them is a category, which the app registers before a notification names it. */
@Single
internal class NotificationCategories {
    // Registering replaces every category, so reading and writing them is one step.
    private val mutex = Mutex()

    suspend fun register(center: UNUserNotificationCenter, actions: List<NotificationAction>) {
        if (actions.isEmpty()) return
        mutex.withLock {
            val known = center.categories()
            if (known.none { it.identifier == actions.categoryId }) center.setNotificationCategories(known + actions.toCategory())
        }
    }

    private suspend fun UNUserNotificationCenter.categories(): Set<UNNotificationCategory> = suspendCancellableCoroutine { done ->
        getNotificationCategoriesWithCompletionHandler { found -> done.resume(found.orEmpty().filterIsInstance<UNNotificationCategory>().toSet()) }
    }
}

/** The same buttons are the same category, whatever they are about. In another language they are another one. */
internal val List<NotificationAction>.categoryId: String get() = joinToString("|") { "${it.options}:${it.label}" }

/** A button's name is its position in the notification. */
internal fun List<NotificationAction>.toCategory(): UNNotificationCategory = UNNotificationCategory.categoryWithIdentifier(
    identifier = categoryId,
    actions = mapIndexed { position, action -> UNNotificationAction.actionWithIdentifier(position.toString(), title = action.label, options = action.options) },
    intentIdentifiers = emptyList<String>(),
    options = UNNotificationCategoryOptionNone,
)

private val NotificationAction.options get() = when (this) {
    is NotificationAction.Open -> UNNotificationActionOptionForeground
    is NotificationAction.Run -> if (needsUnlock) UNNotificationActionOptionAuthenticationRequired else UNNotificationActionOptionNone
}