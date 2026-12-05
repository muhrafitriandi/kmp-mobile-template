package com.yandey.kmplate.core.observability.di

import android.content.Context
import com.yandey.kmplate.core.observability.AppInfo
import com.yandey.kmplate.core.observability.BuildKonfig
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Single

@Single
fun appInfo(@Provided context: Context): AppInfo = AppInfo(
    version = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty(),
    environment = BuildKonfig.ENVIRONMENT,
)