package com.yandey.kmplate.core.observability.di

import android.content.Context
import com.yandey.kmplate.core.common.app.AppInfo
import com.yandey.kmplate.core.common.environment.EnvironmentConfig
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Single

/** The app's version name and environment, for crash reports and analytics. */
@Single
fun appInfo(@Provided context: Context, @Provided environment: EnvironmentConfig): AppInfo = AppInfo(
    version = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty(),
    environment = environment.name,
)