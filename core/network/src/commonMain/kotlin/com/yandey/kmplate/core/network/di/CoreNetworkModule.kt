package com.yandey.kmplate.core.network.di

import co.touchlab.kermit.Logger
import com.yandey.kmplate.core.common.app.AppInfo
import com.yandey.kmplate.core.common.environment.EnvironmentConfig
import com.yandey.kmplate.core.network.CoreNetworkEnvironment
import com.yandey.kmplate.core.network.LoginExpiry
import com.yandey.kmplate.core.network.MediaHttpClient
import com.yandey.kmplate.core.network.NetworkConfig
import com.yandey.kmplate.core.network.TokenProvider
import com.yandey.kmplate.core.network.VersionSupport
import com.yandey.kmplate.core.network.createHttpClient
import com.yandey.kmplate.core.network.createMediaHttpClient
import com.yandey.kmplate.core.network.engine.createPlatformEngine
import com.yandey.kmplate.core.network.from
import com.yandey.kmplate.core.network.header.DeviceInfo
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
 * HTTP for the whole app (kmp-network). Header providers are `@Single` classes, collected as `List<HeaderProvider>`; the engine
 * and `ConnectivityObserver` come from androidMain / iosMain, the app version from the one `AppInfo` binding. `TokenProvider` is bound by whoever owns authentication.
 */
@Module
@ComponentScan("com.yandey.kmplate.core.network")
@Configuration
class CoreNetworkModule {
    /** The only place the app's [EnvironmentConfig] is read for networking. */
    @Single
    fun networkConfig(@Provided environment: EnvironmentConfig): NetworkConfig = NetworkConfig.from(CoreNetworkEnvironment(environment))

    /** The OS and model from the platform; the app version from [AppInfo], never read from the platform a second time. */
    @Single
    fun deviceInfo(appInfo: AppInfo): DeviceInfo = currentDeviceInfo(appVersion = appInfo.version)

    /** The app's one [HttpClient], built by [createHttpClient] with every bound [HeaderProvider]. */
    @Single
    fun httpClient(
        engine: HttpClientEngine,
        config: NetworkConfig,
        headerProviders: List<HeaderProvider>,
        tokens: TokenProvider,
        logger: Logger,
        versionSupport: VersionSupport,
        loginExpiry: LoginExpiry,
    ): HttpClient = createHttpClient(engine, config, headerProviders, tokens, logger, versionSupport, loginExpiry)

    /**
     * For images and other public files (ADR 0037), on an engine of its own: the API's carries the debug inspector, whose
     * history they would fill.
     */
    @Single
    fun mediaHttpClient(config: NetworkConfig, logger: Logger): MediaHttpClient = createMediaHttpClient(createPlatformEngine(config), config, logger)
}