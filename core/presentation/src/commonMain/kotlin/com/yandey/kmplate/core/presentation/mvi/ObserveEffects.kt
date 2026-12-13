package com.yandey.kmplate.core.presentation.mvi

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * Collects a ViewModel's effects while the screen is at least STARTED; effects sent meanwhile wait in the ViewModel's channel.
 * `Main.immediate` runs the handler without an extra main-queue dispatch, narrowing (not closing) the window in which a lifecycle
 * stop can cancel it after the effect was received (kotlin-flows skill, "ObserveEffects" section).
 */
@Composable
public fun <F> ObserveEffects(effects: Flow<F>, onEffect: suspend (F) -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnEffect by rememberUpdatedState(onEffect)
    LaunchedEffect(effects, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            withContext(Dispatchers.Main.immediate) {
                effects.collect { currentOnEffect(it) }
            }
        }
    }
}