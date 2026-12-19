package com.yandey.kmplate.appearance

import com.yandey.kmplate.core.presentation.appearance.Appearance
import com.yandey.kmplate.core.presentation.appearance.AppearanceSource
import com.yandey.kmplate.core.presentation.mvi.MviViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import org.koin.core.annotation.KoinViewModel
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * The theme of the whole app: null until the stored choice is known, then never null again. With no source, or once
 * [APPEARANCE_WAIT_LIMIT] has passed without an answer, the system's look.
 */
data class AppearanceUiState(val appearance: Appearance? = null)

/**
 * Reads the app's look through [AppearanceSource] only, so the shell depends on no feature (ADR 0013). Every binding is
 * collected: none means "follow the system", and more than one is a wiring mistake that fails at once. The shell draws
 * once [AppearanceUiState.appearance] is set, and Android keeps its splash screen until then (ADR 0023).
 */
@KoinViewModel
class AppearanceViewModel(sources: List<AppearanceSource>) : MviViewModel<AppearanceUiState, Nothing, Nothing>(AppearanceUiState()) {
    init {
        require(sources.size <= 1) { "At most one AppearanceSource, found ${sources.size}: ${sources.map { it::class.simpleName }}" }
        val source = sources.singleOrNull()
        if (source == null) {
            updateState { copy(appearance = Appearance()) }
        } else {
            collectIntoState(source.appearance.filterNotNull()) { copy(appearance = it) }
            // A store that doesn't answer must not hold the app: after the limit, the system's look until it does.
            launchSingle(Work.WAIT_LIMIT) {
                delay(APPEARANCE_WAIT_LIMIT)
                updateState { copy(appearance = appearance ?: Appearance()) }
            }
        }
    }

    override fun onEvent(event: Nothing) = Unit

    private enum class Work { WAIT_LIMIT }
}

/** The longest the app waits for the stored appearance before it draws with the system's look. A store read takes milliseconds. */
val APPEARANCE_WAIT_LIMIT: Duration = 1.seconds