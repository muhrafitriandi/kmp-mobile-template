package com.yandey.kmplate.core.network.header

import android.os.Build
import java.util.Locale

private const val PLATFORM_ANDROID = "android"

actual fun currentLanguageTag(): String = Locale.getDefault().toLanguageTag()

actual fun currentDeviceInfo(appVersion: String): DeviceInfo = DeviceInfo(
    platform = PLATFORM_ANDROID,
    osVersion = Build.VERSION.RELEASE,
    model = "${Build.MANUFACTURER} ${Build.MODEL}",
    appVersion = appVersion,
)