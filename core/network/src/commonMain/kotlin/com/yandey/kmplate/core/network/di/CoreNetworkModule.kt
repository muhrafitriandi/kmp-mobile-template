package com.yandey.kmplate.core.network.di

import co.touchlab.kermit.Logger
import com.yandey.kmplate.core.network.NetworkConfig
import com.yandey.kmplate.core.network.TokenProvider
import com.yandey.kmplate.core.network.createHttpClient
import com.yandey.kmplate.core.network.engine.createPlatformEngine
import com.yandey.kmplate.core.network.fromBuildKonfig
import com.yandey.kmplate.core.network.header.ClientIdHeaderProvider
import com.yandey.kmplate.core.network.header.DeviceInfo
import com.yandey.kmplate.core.network.header.DeviceInfoHeaderProvider
import com.yandey.kmplate.core.network.header.HeaderProvider
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single

/**
 * HTTP for the whole app (kmp-network). Header providers are collected with every `HeaderProvider` binding; `DeviceInfo` and
 * `ConnectivityObserver` come from androidMain / iosMain. `TokenProvider` is bound by whoever owns authentication.
 */
@Module
@ComponentScan("com.yandey.kmplate.core.network")
@Configuration
class CoreNetworkModule {
    /** The only place BuildKonfig is read for networking. */
    @Single
    fun networkConfig(): NetworkConfig = NetworkConfig.fromBuildKonfig()

    @Single
    fun httpClientEngine(config: NetworkConfig): HttpClientEngine = createPlatformEngine(config)

    @Single(binds = [HeaderProvider::class])
    fun clientIdHeaderProvider(config: NetworkConfig): ClientIdHeaderProvider = ClientIdHeaderProvider(config.clientId)

    @Single(binds = [HeaderProvider::class])
    fun deviceInfoHeaderProvider(deviceInfo: DeviceInfo): DeviceInfoHeaderProvider = DeviceInfoHeaderProvider(deviceInfo)

    @Single
    fun httpClient(
        engine: HttpClientEngine,
        config: NetworkConfig,
        headerProviders: List<HeaderProvider>,
        tokens: TokenProvider,
        logger: Logger,
    ): HttpClient = createHttpClient(engine, config, headerProviders, tokens, logger)
}