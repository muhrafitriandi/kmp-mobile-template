package com.yandey.kmplate.core.observability.di

import com.yandey.kmplate.core.observability.AppInfo
import com.yandey.kmplate.core.observability.BuildKonfig
import org.koin.core.annotation.Single
import platform.Foundation.NSBundle

private const val BUNDLE_VERSION_KEY = "CFBundleShortVersionString"

@Single
fun appInfo(): AppInfo = AppInfo(
    version = NSBundle.mainBundle.objectForInfoDictionaryKey(BUNDLE_VERSION_KEY) as? String ?: "",
    environment = BuildKonfig.ENVIRONMENT,
)