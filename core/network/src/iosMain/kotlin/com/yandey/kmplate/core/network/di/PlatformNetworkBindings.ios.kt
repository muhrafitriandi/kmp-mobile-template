package com.yandey.kmplate.core.network.di

import com.yandey.kmplate.core.network.header.DeviceInfo
import com.yandey.kmplate.core.network.header.currentDeviceInfo
import org.koin.core.annotation.Single
import platform.Foundation.NSBundle

private const val BUNDLE_VERSION_KEY = "CFBundleShortVersionString"

/** The app's marketing version from Info.plist, so it is never duplicated in config. */
@Single
fun deviceInfo(): DeviceInfo = currentDeviceInfo(appVersion = NSBundle.mainBundle.objectForInfoDictionaryKey(BUNDLE_VERSION_KEY) as? String ?: "")