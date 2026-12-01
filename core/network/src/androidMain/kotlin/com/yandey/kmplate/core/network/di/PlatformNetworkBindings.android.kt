package com.yandey.kmplate.core.network.di

import android.content.Context
import com.yandey.kmplate.core.network.header.DeviceInfo
import com.yandey.kmplate.core.network.header.currentDeviceInfo
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Single

/** The app's versionName from the package manager, so it is never duplicated in config. */
@Single
fun deviceInfo(@Provided context: Context): DeviceInfo {
    val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
    return currentDeviceInfo(appVersion = packageInfo.versionName.orEmpty())
}