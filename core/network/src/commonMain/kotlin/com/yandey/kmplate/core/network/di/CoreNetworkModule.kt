package com.yandey.kmplate.core.network.di

import co.touchlab.kermit.Logger
import com.yandey.kmplate.core.common.app.AppInfo
import com.yandey.kmplate.core.common.environment.EnvironmentConfig
import com.yandey.kmplate.core.network.CoreNetworkEnvironment
import com.yandey.kmplate.core.network.NetworkConfig
import com.yandey.kmplate.core.network.TokenProvider
import com.yandey.kmplate.core.network.createHttpClient
import com.yandey.kmplate.core.network.from
import com.yandey.kmplate.core.network.header.ClientIdHeaderProvider
import com.yandey.kmplate.core.network.header.DeviceInfo
import com.yandey.kmplate.core.network.header.DeviceInfoHeaderProvider
import com.yandey.kmplate.core.network.header.HeaderProvider
import com.yandey.kmplate.core.network.header.currentDeviceInfo
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Single

/**
 * HTTP for the whole app (kmp-network). Header providers are collected with every `HeaderProvider` binding; the engine
 * and `ConnectivityObserver` come from androidMain / iosMain, the app version from the one `AppInfo` binding. `TokenProvider` is bound by whoever owns authentication.
 */
@Module
@ComponentScan("com.yandey.kmplate.core.network")
@Configuration
class CoreNetworkModule {
    /** The only place the app's [EnvironmentConfig] is read for networking. */
    @Single
    fun networkConfig(@Provided environment: EnvironmentConfig): NetworkConfig = NetworkConfig.from(CoreNetworkEnvironment(environment))

    /** Sends the client id from [NetworkConfig] on every request. */
    @Single(binds = [HeaderProvider::class])
    fun clientIdHeaderProvider(config: NetworkConfig): ClientIdHeaderProvider = ClientIdHeaderProvider(config.clientId)

    /** The OS and model from the platform; the app version from [AppInfo], never read from the platform a second time. */
    @Single
    fun deviceInfo(appInfo: AppInfo): DeviceInfo = currentDeviceInfo(appVersion = appInfo.version)

    /** Sends [DeviceInfo] on every request. */
    @Single(binds = [HeaderProvider::class])
    fun deviceInfoHeaderProvider(deviceInfo: DeviceInfo): DeviceInfoHeaderProvider = DeviceInfoHeaderProvider(deviceInfo)

    /** The app's one [HttpClient], built by [createHttpClient] with every bound [HeaderProvider]. */
    @Single
    fun httpClient(
        engine: HttpClientEngine,
        config: NetworkConfig,
        headerProviders: List<HeaderProvider>,
        tokens: TokenProvider,
        logger: Logger,
    ): HttpClient = createHttpClient(engine, config, headerProviders, tokens, logger)
}