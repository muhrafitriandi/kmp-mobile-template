package com.yandey.kmplate.core.webview

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface FromTestPage {
    @Serializable
    @SerialName("ready")
    data object Ready : FromTestPage

    @Serializable
    @SerialName("paid")
    data class Paid(val orderId: String) : FromTestPage
}

@Serializable
internal sealed interface ToTestPage {
    @Serializable
    @SerialName("name")
    data class ShowName(val name: String) : ToTestPage
}

internal fun testBridge(onMessage: (FromTestPage) -> Unit) = WebBridge(FromTestPage.serializer(), ToTestPage.serializer(), onMessage)