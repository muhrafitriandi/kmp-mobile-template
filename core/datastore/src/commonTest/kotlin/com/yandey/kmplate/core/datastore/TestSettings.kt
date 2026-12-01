package com.yandey.kmplate.core.datastore

import com.yandey.kmplate.core.common.coroutines.AppDispatchers
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class TestSettings(
    @SerialName("themeMode") val themeMode: String = "SYSTEM",
    @SerialName("launchCount") val launchCount: Int = 0,
)

internal object TestSettingsSerializer : JsonDataStoreSerializer<TestSettings>(TestSettings(), TestSettings.serializer())

internal class TestAppDispatchers(dispatcher: CoroutineDispatcher) : AppDispatchers {
    override val main = dispatcher
    override val io = dispatcher
    override val default = dispatcher
}