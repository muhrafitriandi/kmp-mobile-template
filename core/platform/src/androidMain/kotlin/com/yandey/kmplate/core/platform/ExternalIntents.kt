package com.yandey.kmplate.core.platform

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.annotation.RequiresApi

/** The intents [ExternalActions] starts. Each starts a new task: they are started from the application context. */
internal object ExternalIntents {
    fun view(url: String): Intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).newTask()

    fun shareText(text: String, subject: String?): Intent {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        if (subject != null) send.putExtra(Intent.EXTRA_SUBJECT, subject)
        return Intent.createChooser(send, null).newTask()
    }

    fun appSettings(packageName: String): Intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)).newTask()

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun languageSettings(packageName: String): Intent = Intent(Settings.ACTION_APP_LOCALE_SETTINGS, Uri.fromParts("package", packageName, null)).newTask()

    fun systemSettings(page: SystemSettingsPage): Intent = Intent(
        when (page) {
            SystemSettingsPage.DeveloperOptions -> Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS
            SystemSettingsPage.InstalledApps -> Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS
        },
    ).newTask()

    private fun Intent.newTask(): Intent = addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}