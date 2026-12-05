package com.yandey.kmplate.core.network.di

import android.content.Context
import com.yandey.kmplate.core.network.NetworkConfig
import com.yandey.kmplate.core.network.engine.createOkHttpEngine
import com.yandey.kmplate.core.network.header.DeviceInfo
import com.yandey.kmplate.core.network.header.currentDeviceInfo
import io.ktor.client.engine.HttpClientEngine
import okhttp3.Interceptor
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Single

/** The app's versionName from the package manager, so it is never duplicated in config. */
@Single
fun deviceInfo(@Provided context: Context): DeviceInfo {
    val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
    return currentDeviceInfo(appVersion = packageInfo.versionName.orEmpty())
}

/**
 * OkHttp with every `okhttp3.Interceptor` the app shell binds: none by default, Chucker in `:androidApp` debug builds
 * (ADR 0006). Shared modules never bind one.
 */
@Single
fun httpClientEngine(config: NetworkConfig, interceptors: List<Interceptor>): HttpClientEngine = createOkHttpEngine(config, interceptors)