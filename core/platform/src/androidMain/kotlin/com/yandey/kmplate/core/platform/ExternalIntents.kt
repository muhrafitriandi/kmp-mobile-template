package com.yandey.kmplate.core.platform

import android.app.admin.DevicePolicyManager
import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.os.Build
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

    fun systemSettings(page: SystemSettingsPage): Intent = when (page) {
        SystemSettingsPage.DeveloperOptions -> Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
        SystemSettingsPage.InstalledApps -> Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS)
        SystemSettingsPage.ScreenLock -> Intent(DevicePolicyManager.ACTION_SET_NEW_PASSWORD)
        SystemSettingsPage.Biometrics -> addBiometrics(Build.VERSION.SDK_INT)
    }.newTask()

    /** The page that leads to every setting of the lock screen, for a phone without the page for [SystemSettingsPage.Biometrics]. */
    fun securitySettings(): Intent = Intent(Settings.ACTION_SECURITY_SETTINGS).newTask()

    /** Without the strength, Android would call a class 2 face enough and close the page at once (ADR 0046). */
    @Suppress("DEPRECATION") // ACTION_FINGERPRINT_ENROLL is the only page on Android 9 and 10.
    private fun addBiometrics(sdk: Int): Intent = when {
        sdk >= Build.VERSION_CODES.R -> Intent(Settings.ACTION_BIOMETRIC_ENROLL).putExtra(Settings.EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED, BIOMETRIC_STRONG)
        sdk >= Build.VERSION_CODES.P -> Intent(Settings.ACTION_FINGERPRINT_ENROLL)
        else -> Intent(Settings.ACTION_SECURITY_SETTINGS)
    }

    /** `BiometricManager.Authenticators.BIOMETRIC_STRONG`. That class is for `core:unlock` only. */
    private const val BIOMETRIC_STRONG = 0x000F

    private fun Intent.newTask(): Intent = addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}