package com.yandey.kmplate.core.network.di

import com.yandey.kmplate.core.network.NetworkConfig
import com.yandey.kmplate.core.network.engine.createPlatformEngine
import io.ktor.client.engine.HttpClientEngine
import org.koin.core.annotation.Single

/** Darwin. iOS has no in-app inspector: traffic is inspected with a proxy (kmp-network, "Inspecting traffic"). */
@Single
public fun httpClientEngine(config: NetworkConfig): HttpClientEngine = createPlatformEngine(config)