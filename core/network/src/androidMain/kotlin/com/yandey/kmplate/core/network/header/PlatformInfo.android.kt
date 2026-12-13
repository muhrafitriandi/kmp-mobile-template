package com.yandey.kmplate.core.network.header

import android.os.Build
import java.util.Locale

private const val PLATFORM_ANDROID = "android"

/** The default locale's language tag, e.g. "en-US". */
actual fun currentLanguageTag(): String = Locale.getDefault().toLanguageTag()

/** Android, its release (e.g. "15"), and the manufacturer and model. */
actual fun currentDeviceInfo(appVersion: String): DeviceInfo = DeviceInfo(
    platform = PLATFORM_ANDROID,
    osVersion = Build.VERSION.RELEASE,
    model = "${Build.MANUFACTURER} ${Build.MODEL}",
    appVersion = appVersion,
)