package com.yandey.kmplate.core.network.header

import platform.Foundation.NSLocale
import platform.Foundation.currentLocale
import platform.Foundation.languageIdentifier
import platform.Foundation.preferredLanguages
import platform.UIKit.UIDevice

private const val PLATFORM_IOS = "ios"

/** The user's first preferred language (what the app UI uses), falling back to the region locale. */
public actual fun currentLanguageTag(): String = // A locale identifier is "en_US"; a language tag (what Accept-Language carries) is "en-US".
    NSLocale.preferredLanguages.firstOrNull() as? String ?: NSLocale.currentLocale.languageIdentifier.replace('_', '-')

/** iOS, its version (e.g. "18.2"), and the device model ("iPhone", "iPad"). */
public actual fun currentDeviceInfo(appVersion: String): DeviceInfo = DeviceInfo(
    platform = PLATFORM_IOS,
    osVersion = UIDevice.currentDevice.systemVersion,
    model = UIDevice.currentDevice.model,
    appVersion = appVersion,
)