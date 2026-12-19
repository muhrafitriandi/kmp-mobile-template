package com.yandey.kmplate.core.observability.di

import com.yandey.kmplate.core.common.app.AppInfo
import com.yandey.kmplate.core.common.environment.EnvironmentConfig
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Single
import platform.Foundation.NSBundle

private const val BUNDLE_VERSION_KEY = "CFBundleShortVersionString"

/** The app's version (`CFBundleShortVersionString`) and environment, for crash reports and analytics. */
@Single
fun appInfo(@Provided environment: EnvironmentConfig): AppInfo = AppInfo(
    version = NSBundle.mainBundle.objectForInfoDictionaryKey(BUNDLE_VERSION_KEY) as? String ?: "",
    environment = environment.name,
)