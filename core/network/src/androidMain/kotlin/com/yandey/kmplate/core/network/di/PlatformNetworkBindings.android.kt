package com.yandey.kmplate.core.network.di

import com.yandey.kmplate.core.network.NetworkConfig
import com.yandey.kmplate.core.network.engine.createOkHttpEngine
import io.ktor.client.engine.HttpClientEngine
import okhttp3.Interceptor
import org.koin.core.annotation.Single

/**
 * OkHttp with every `okhttp3.Interceptor` the app shell binds: none by default, Chucker in `:androidApp` debug builds
 * (ADR 0006). Shared modules never bind one.
 */
@Single
public fun httpClientEngine(config: NetworkConfig, interceptors: List<Interceptor>): HttpClientEngine = createOkHttpEngine(config, interceptors)