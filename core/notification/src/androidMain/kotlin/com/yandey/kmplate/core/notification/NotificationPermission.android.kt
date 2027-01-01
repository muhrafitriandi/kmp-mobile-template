package com.yandey.kmplate.core.notification

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext

/** Android 13+ asks. Before, notifications are allowed until the user turns them off, and there is no question to ask. */
@Composable
actual fun rememberNotificationPermission(onAnswer: (allowed: Boolean) -> Unit): NotificationPermission {
    val currentOnAnswer by rememberUpdatedState(onAnswer)
    val notifications = LocalContext.current.notificationManager
    val question = rememberLauncherForActivityResult(RequestPermission()) { currentOnAnswer(notifications.areNotificationsEnabled()) }
    return remember(question, notifications) {
        NotificationPermission {
            val allowed = notifications.areNotificationsEnabled()
            if (allowed || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                currentOnAnswer(allowed)
            } else {
                question.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

internal val Context.notificationManager: NotificationManager
    get() = getSystemService(NotificationManager::class.java)