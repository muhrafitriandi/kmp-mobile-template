package com.yandey.kmplate.core.notification

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.Settings

/** Where Android finds the sound; null is silence. */
internal fun NotificationSound.uri(context: Context): Uri? = when (this) {
    NotificationSound.Default -> Settings.System.DEFAULT_NOTIFICATION_URI
    NotificationSound.Silent -> null
    is NotificationSound.Custom -> sound.uri(context)
}

/** By its name: a channel keeps the address over updates of the app, which may change the number. */
private fun BundledSound.uri(context: Context): Uri = Uri.Builder()
    .scheme(ContentResolver.SCHEME_ANDROID_RESOURCE)
    .authority(context.packageName)
    .appendPath(context.resources.getResourceTypeName(resource))
    .appendPath(context.resources.getResourceEntryName(resource))
    .build()

/** A sound without its file doesn't compile, and a release build sees that the file is used. */
private val BundledSound.resource: Int
    get() = when (this) {
        BundledSound.REMINDER_BELL -> R.raw.reminder_bell
    }