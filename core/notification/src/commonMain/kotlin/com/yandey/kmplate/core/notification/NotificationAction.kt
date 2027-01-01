package com.yandey.kmplate.core.notification

import com.yandey.kmplate.core.common.report.UnexpectedFailures
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.koin.core.annotation.Factory

/** A button of a notification. The notification goes when the user taps one. */
@Serializable
sealed interface NotificationAction {
    /** One to three words in the user's language, from the app's strings: never a name or a number in it, because iOS keeps every label. */
    val label: String

    /**
     * Opens a screen of the app.
     *
     * @property link The screen's deep link, as [AppNotification.link].
     */
    @Serializable
    @SerialName("open")
    data class Open(
        override val label: String,
        val link: String,
    ) : NotificationAction

    /**
     * Does something without opening the app, also when it is closed.
     *
     * @property handler The [NotificationActionHandler.id] of what runs.
     * @property argument What the handler has to know, such as an id: never a secret.
     * @property needsUnlock Asks for the phone's owner first, because buttons also work on the lock screen: for anything that
     * deletes, pays or sends. Before Android 12 the system can't ask, so there the button opens the notification's link.
     */
    @Serializable
    @SerialName("run")
    data class Run(
        override val label: String,
        val handler: String,
        val argument: String = "",
        val needsUnlock: Boolean = false,
    ) : NotificationAction
}

/**
 * What a [NotificationAction.Run] does. Bound with `@Factory` in the feature's `presentation` module and found by its [id];
 * a thin adapter that calls one use case.
 */
interface NotificationActionHandler {
    /** The name a button refers to, `<feature>.<what>`: stable, because a shown notification keeps it over an update of the app. */
    val id: String

    /**
     * Does the work, in at most 20 seconds and harmless when it runs twice: Android repeats it after it was interrupted. What
     * needs the network goes on as a background task or a pending write, which wait for a connection.
     *
     * @param notification The one with the button, without its picture.
     */
    suspend fun run(notification: AppNotification, argument: String)
}

/** The button the user tapped. */
@Serializable
internal data class TappedAction(
    val notification: AppNotification,
    val action: NotificationAction.Run,
)

/** Every feature's handlers. Two with one id are a bug, so building it fails. */
@Factory
internal class NotificationActions(handlers: List<NotificationActionHandler>) {
    private val byId = handlers.associateBy { it.id }

    init {
        require(byId.size == handlers.size) { "Two notification action handlers share an id: ${handlers.map { it.id }.sorted()}" }
    }

    suspend fun run(tapped: TappedAction) {
        val handler = byId[tapped.action.handler]
        // A wrong name, or a notification of an older release: there is nobody to tell but us.
        if (handler ==
            null
        ) {
            UnexpectedFailures.report(IllegalStateException("No handler for the notification action ${tapped.action.handler}"))
        } else {
            handler.run(tapped.notification, tapped.action.argument)
        }
    }
}