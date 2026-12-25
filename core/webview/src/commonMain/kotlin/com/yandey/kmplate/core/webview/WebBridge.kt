package com.yandey.kmplate.core.webview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.yandey.kmplate.core.common.report.UnexpectedFailures
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer

/**
 * Typed messages between a page and the app, for [WebPage]'s `bridge` (ADR 0035). [FromPage] and [ToPage] are `@Serializable`
 * sealed types; each message travels as JSON with its `@SerialName` as `type`. Only the page itself on an allowed site is heard,
 * never content it embeds.
 *
 * On both platforms the page finds `window.appBridge`:
 *
 * ```
 * appBridge.onmessage = (event) => handle(JSON.parse(event.data));
 * appBridge.postMessage(JSON.stringify({ type: "ready" }));
 * ```
 *
 * The page speaks first: what the app sends before that waits for it, so no message is lost while the page starts.
 */
@Stable
class WebBridge<FromPage : Any, ToPage : Any> internal constructor(
    private val fromPage: KSerializer<FromPage>,
    private val toPage: KSerializer<ToPage>,
    private val onMessage: (FromPage) -> Unit,
) {
    private var page: ((String) -> Unit)? = null
    private val waiting = ArrayDeque<String>()

    /** Sends [message] to the page, or as soon as the page has spoken. Call it on the main thread. */
    fun send(message: ToPage) {
        val text = json.encodeToString(toPage, message)
        page?.invoke(text) ?: waiting.addLast(text)
    }

    /** [text] came from the page, which can be answered through [reply]. A message that isn't a [FromPage] is reported and dropped. */
    internal fun receive(text: String, reply: (String) -> Unit) {
        page = reply
        while (waiting.isNotEmpty()) reply(waiting.removeFirst())
        val message = try {
            json.decodeFromString(fromPage, text)
        } catch (_: SerializationException) {
            // Without the cause: its message quotes the text, which can hold what a user typed.
            return UnexpectedFailures.report(UnreadableWebMessageException())
        }
        onMessage(message)
    }

    /** The page is gone, or another one loads: it has to speak first again. */
    internal fun disconnect() {
        page = null
    }

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
    }
}

/** A page sent something the app's message type doesn't describe: the page and the app disagree about their messages. */
internal class UnreadableWebMessageException : Exception("A web page sent a message this app can't read")

/** What the page calls the bridge: `window.appBridge`. */
internal const val BRIDGE_NAME = "appBridge"

/**
 * A [WebBridge] for as long as the screen is shown. Turn a message into an event of the screen in [onMessage], and call
 * [WebBridge.send] when the ViewModel's effect asks for it.
 */
@Composable
inline fun <reified FromPage : Any, reified ToPage : Any> rememberWebBridge(noinline onMessage: (FromPage) -> Unit): WebBridge<FromPage, ToPage> =
    rememberWebBridge(serializer<FromPage>(), serializer<ToPage>(), onMessage)

/** [rememberWebBridge] with the serializers named, for a type that isn't known where the bridge is made. */
@Composable
fun <FromPage : Any, ToPage : Any> rememberWebBridge(
    fromPage: KSerializer<FromPage>,
    toPage: KSerializer<ToPage>,
    onMessage: (FromPage) -> Unit,
): WebBridge<FromPage, ToPage> {
    val currentOnMessage by rememberUpdatedState(onMessage)
    return remember { WebBridge(fromPage, toPage) { currentOnMessage(it) } }
}