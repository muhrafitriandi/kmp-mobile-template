package com.yandey.kmplate.core.common.startup

/**
 * Work the app finishes before its first frame (ADR 0023), so nothing the first frame shows starts from a default and
 * then jumps. Declare it as a `@Single` binding next to what it reads; `LaunchGate` in `:composeApp` collects every
 * declared one and keeps the splash screen up until all are done, at most `LaunchGate.LIMIT`. Declare one only for what
 * the first frame shows: the launch waits for the slowest. A preferences file becomes one with `KeyValueStore.preload`.
 *
 * @property name What it reads, named in the log line when it outlasts the limit.
 */
class Preload(
    val name: String,
    private val work: suspend () -> Unit,
) {
    /** Returns once the work is done. */
    suspend fun await() {
        work()
    }
}