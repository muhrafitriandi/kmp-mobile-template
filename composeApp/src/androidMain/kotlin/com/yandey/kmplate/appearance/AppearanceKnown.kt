package com.yandey.kmplate.appearance

import androidx.activity.ComponentActivity
import org.koin.androidx.viewmodel.ext.android.getViewModel

/**
 * For the Android splash screen (ADR 0023): true once the stored theme is known, so the first frame has it. Reads the
 * activity's [AppearanceViewModel], the instance `App()` gets from `koinViewModel()` in the same activity (same store, same
 * key), so `:androidApp` never sees a ViewModel.
 */
fun ComponentActivity.appearanceKnown(): () -> Boolean {
    val viewModel = getViewModel<AppearanceViewModel>()
    return { viewModel.state.value.appearance != null }
}