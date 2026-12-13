package com.yandey.kmplate.appearance

import com.yandey.kmplate.core.presentation.appearance.Appearance
import com.yandey.kmplate.core.presentation.appearance.AppearanceSource
import com.yandey.kmplate.core.presentation.mvi.MviViewModel
import org.koin.core.annotation.KoinViewModel

/** The theme of the whole app. Never empty: the source's current value, or the system's look when no feature binds one. */
data class AppearanceUiState(val appearance: Appearance = Appearance())

/**
 * Reads the app's look through [AppearanceSource] only, so the shell depends on no feature (ADR 0013). Every binding is
 * collected: none means "follow the system", and more than one is a wiring mistake that fails at once.
 */
@KoinViewModel
class AppearanceViewModel(sources: List<AppearanceSource>) : MviViewModel<AppearanceUiState, Nothing, Nothing>(AppearanceUiState()) {
    init {
        require(sources.size <= 1) { "At most one AppearanceSource, found ${sources.size}: ${sources.map { it::class.simpleName }}" }
        sources.singleOrNull()?.let { source ->
            updateState { copy(appearance = source.appearance.value) }
            collectIntoState(source.appearance) { copy(appearance = it) }
        }
    }

    override fun onEvent(event: Nothing) = Unit
}