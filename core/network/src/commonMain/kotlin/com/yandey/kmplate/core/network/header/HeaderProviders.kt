package com.yandey.kmplate.core.network.header

import com.yandey.kmplate.core.common.locale.AppLanguages
import com.yandey.kmplate.core.network.NetworkConfig
import io.ktor.http.HttpHeaders
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.koin.core.annotation.Single
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** The platform's current language tag (`en-US`), read per request so a language change applies immediately. */
expect fun currentLanguageTag(): String

/** This device, for support and analytics on the backend. [appVersion] comes from the app module (versionName). */
expect fun currentDeviceInfo(appVersion: String): DeviceInfo

/**
 * The device, sent as JSON in `X-Device-Info`.
 *
 * @property platform "android" or "ios".
 * @property osVersion The OS version.
 * @property model The device model.
 * @property appVersion The app's version name.
 */
@Serializable
data class DeviceInfo(
    @SerialName("platform") val platform: String,
    @SerialName("osVersion") val osVersion: String,
    @SerialName("model") val model: String,
    @SerialName("appVersion") val appVersion: String,
)

/**
 * The language the UI shows, so server text matches the screens: the device's language when the app ships it,
 * otherwise the default (`AppLanguages.uiLocaleTag`). Read per request, so a language change applies at once.
 */
@Single
class AcceptLanguageHeaderProvider : HeaderProvider {
    override suspend fun provide(): Pair<String, String> = HttpHeaders.AcceptLanguage to AppLanguages.uiLocaleTag(currentLanguageTag())
}

/** Sends the client id from [NetworkConfig] as `X-Client-Id`. */
@Single
class ClientIdHeaderProvider(config: NetworkConfig) : HeaderProvider {
    private val clientId = config.clientId

    override suspend fun provide(): Pair<String, String> = HttpHeaderNames.CLIENT_ID to clientId
}

/** A new id per request, so client and server logs of one call can be matched. */
@Single
class RequestIdHeaderProvider : HeaderProvider {
    @OptIn(ExperimentalUuidApi::class)
    override suspend fun provide(): Pair<String, String> = HttpHeaderNames.REQUEST_ID to Uuid.random().toString()
}

/** Encoded once: the device doesn't change while the app runs. */
@Single
class DeviceInfoHeaderProvider(deviceInfo: DeviceInfo) : HeaderProvider {
    private val header = HttpHeaderNames.DEVICE_INFO to Json.encodeToString(DeviceInfo.serializer(), deviceInfo)

    override suspend fun provide(): Pair<String, String> = header
}