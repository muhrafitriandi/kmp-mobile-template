package com.yandey.kmplate.startup

import co.touchlab.kermit.Logger
import com.yandey.kmplate.core.common.coroutines.ApplicationScope
import com.yandey.kmplate.core.common.startup.Preload
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.core.annotation.Single
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Holds the app's first frame until every declared [Preload] is done (ADR 0023): `AppShell` draws nothing until
 * [isOpen], and Android keeps its splash screen. The preloads run at once and side by side, from the moment the gate is first
 * asked for (`initKoin`). With none declared the gate is open from the start.
 * After [LIMIT] it opens anyway, so a slow or broken read can't keep the app closed, and the late ones are logged; they
 * keep running, and what they read shows up when they finish.
 */
@Single
class LaunchGate(
    preloads: List<Preload>,
    scope: ApplicationScope,
    logger: Logger,
) {
    private val open = MutableStateFlow(preloads.isEmpty())

    /** True once every preload is done, or [LIMIT] has passed. It never closes again. */
    val isOpen: StateFlow<Boolean> = open.asStateFlow()

    init {
        if (preloads.isNotEmpty()) {
            scope.launch {
                val running = preloads.map { it to async { it.await() } }
                withTimeoutOrNull(LIMIT) { running.forEach { (_, work) -> work.await() } }
                    ?: logger.w { "Launched after $LIMIT without: ${running.filterNot { it.second.isCompleted }.map { it.first.name }}" }
                kotlinx.coroutines.delay(400) // probe: a late gate
                open.value = true
            }
        }
    }

    companion object {
        /** The longest the first frame waits. A small preferences file is read in milliseconds. */
        val LIMIT: Duration = 1.seconds
    }
}