package com.yandey.kmplate.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.update
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer

/**
 * Names a value one screen hands back to the screen under it ([Navigator.goBack] with a result), and how it is saved: a
 * result waits in saved state until that screen reads it, so process death on Android between the two doesn't lose it. Declare one
 * key per kind of result, next to the screen that sends it (kmp-navigation, "Screen results").
 */
class ResultKey<T>(
    /** Unique in the app, e.g. `registration.country`. */
    val name: String,
    /** How the result is written into saved state. */
    val serializer: KSerializer<T>,
)

/** A [ResultKey] for a `@Serializable` (or built-in) [T]. */
inline fun <reified T> ResultKey(name: String): ResultKey<T> = ResultKey(name, serializer<T>())

/**
 * Calls [onResult] with each result for [key] sent back to this screen, once each. Call it in the Entry of the screen that
 * opened the sender, next to `ObserveEffects`, and hand the value to the ViewModel as an event.
 */
@Composable
fun <T> ObserveResults(
    navigator: Navigator,
    key: ResultKey<T>,
    onResult: (T) -> Unit,
) {
    val currentOnResult by rememberUpdatedState(onResult)
    LaunchedEffect(navigator, key) { navigator.results(key).collect { currentOnResult(it) } }
}

/**
 * The results sent back and not read yet, encoded as JSON by key name. Saved with the back stack ([Saver]). Each [put]
 * counts as a new value ([sent]), so a result equal to the one just read is delivered again instead of being taken for it.
 */
internal class PendingResults(saved: Map<String, String> = emptyMap()) {
    private data class Pending(
        val values: Map<String, String>,
        val sent: Int,
    )

    private val state = MutableStateFlow(Pending(saved, sent = 0))

    fun <T> put(key: ResultKey<T>, result: T) = state.update { Pending(it.values + (key.name to Json.encodeToString(key.serializer, result)), it.sent + 1) }

    /** Each result for [key], taken out as it is read: a second reader gets nothing. */
    fun <T> of(key: ResultKey<T>): Flow<T> = state.mapNotNull { take(key) }

    fun clear() = state.update { it.copy(values = emptyMap()) }

    private fun <T> take(key: ResultKey<T>): T? {
        var taken: String? = null
        state.update { current ->
            taken = current.values[key.name]
            current.copy(values = current.values - key.name)
        }
        return taken?.let { Json.decodeFromString(key.serializer, it) }
    }

    private fun saved(): List<String> = state.value.values.flatMap { (name, value) -> listOf(name, value) }

    companion object {
        /** Key and value one after the other: a list of strings is saveable on every platform. */
        val Saver: Saver<PendingResults, Any> = listSaver(
            save = { it.saved() },
            restore = { flat -> PendingResults(flat.chunked(2).associate { (name, value) -> name to value }) },
        )
    }
}