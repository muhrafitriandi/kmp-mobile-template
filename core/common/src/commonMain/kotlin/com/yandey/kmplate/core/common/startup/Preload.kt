package com.yandey.kmplate.core.common.startup

/**
 * Work the app finishes before its first frame (ADR 0023), so nothing the first frame shows starts from a default and
 * then jumps. Declare it as an annotated `@Single` class next to what it reads, its own class so Koin never confuses two
 * of them (`internal class AppSettingsPreload(store: AppSettingsStore) : Preload by store.preload(…)`); `LaunchGate` in
 * `:composeApp` collects every declared one and keeps the splash screen up until all are done, at most `LaunchGate.LIMIT`.
 * Declare one only for what the first frame shows: the launch waits for the slowest. A preferences file becomes one with
 * `KeyValueStore.preload`.
 */
interface Preload {
    /** What it reads, named in the log line when it outlasts the limit. */
    val name: String

    /** Returns once the work is done. */
    suspend fun await()
}

/** A [Preload] named [name] that runs [work]. */
fun Preload(name: String, work: suspend () -> Unit): Preload = object : Preload {
    override val name = name

    override suspend fun await() = work()
}