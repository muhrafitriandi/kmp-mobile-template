package com.yandey.kmplate.core.network.header

import android.os.Build
import java.util.Locale

private const val PLATFORM_ANDROID = "android"

public actual fun currentLanguageTag(): String = Locale.getDefault().toLanguageTag()

public actual fun currentDeviceInfo(appVersion: String): DeviceInfo = DeviceInfo(
    platform = PLATFORM_ANDROID,
    osVersion = Build.VERSION.RELEASE,
    model = "${Build.MANUFACTURER} ${Build.MODEL}",
    appVersion = appVersion,
)