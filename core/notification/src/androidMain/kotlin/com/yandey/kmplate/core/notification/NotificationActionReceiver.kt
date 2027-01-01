package com.yandey.kmplate.core.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.yandey.kmplate.core.background.BackgroundScheduler
import com.yandey.kmplate.core.background.OneTimeTask
import com.yandey.kmplate.core.common.coroutines.ApplicationScope
import kotlinx.coroutines.launch
import org.koin.core.annotation.Factory
import org.koin.mp.KoinPlatform

/** Gets the tap on a button, also when the app was closed: Android starts the app's process for it, without a screen. */
internal class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val tapped = intent.getStringExtra(TAPPED)?.let(TappedAction.serializer()::restore) ?: return
        val koin = KoinPlatform.getKoin() // Android creates this class, so nothing can be injected into it
        val done = goAsync()
        koin.get<ApplicationScope>().launch {
            try {
                koin.get<TappedActions>().take(tapped)
            } finally {
                done.finish()
            }
        }
    }

    internal companion object {
        const val TAPPED = "tapped"
    }
}

/** Hands the work to `core:background`: a receiver has only seconds, and WorkManager repeats work that was interrupted. */
@Factory
internal class TappedActions(
    private val tray: NotificationTray,
    private val scheduler: BackgroundScheduler,
) {
    suspend fun take(tapped: TappedAction) {
        tray.remove(tapped.notification.id) // Android leaves it there
        // A failure is reported by the scheduler.
        scheduler.enqueue(OneTimeTask(NotificationTasks.RunAction, tapped, uniqueKey = "${tapped.notification.id}/${tapped.action.handler}/${tapped.action.argument}"))
    }
}