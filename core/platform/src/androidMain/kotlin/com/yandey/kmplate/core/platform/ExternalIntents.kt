package com.yandey.kmplate.core.platform

import android.app.admin.DevicePolicyManager
import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/** The intents [ExternalActions] starts. Each starts a new task: they are started from the application context. */
internal object ExternalIntents {
    fun view(url: String): Intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).newTask()

    fun shareText(text: String, subject: String?): Intent {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        if (subject != null) send.putExtra(Intent.EXTRA_SUBJECT, subject)
        return Intent.createChooser(send, null).newTask()
    }

    fun viewFile(address: Uri, mimeType: String): Intent = Intent(Intent.ACTION_VIEW).setDataAndType(address, mimeType).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION).newTask()

    fun shareFile(address: Uri, mimeType: String): Intent {
        val send = Intent(Intent.ACTION_SEND).setType(mimeType).putExtra(Intent.EXTRA_STREAM, address).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        // The clip lets the chooser show a preview, and carries the permission to the app that is chosen.
        send.clipData = ClipData.newRawUri(null, address)
        return Intent.createChooser(send, null).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION).newTask()
    }

    fun appSettings(packageName: String): Intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)).newTask()

    fun systemSettings(page: SystemSettingsPage): Intent = Intent(
        when (page) {
            SystemSettingsPage.DeveloperOptions -> Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS
            SystemSettingsPage.InstalledApps -> Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS
            SystemSettingsPage.ScreenLock -> DevicePolicyManager.ACTION_SET_NEW_PASSWORD
        },
    ).newTask()

    private fun Intent.newTask(): Intent = addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}