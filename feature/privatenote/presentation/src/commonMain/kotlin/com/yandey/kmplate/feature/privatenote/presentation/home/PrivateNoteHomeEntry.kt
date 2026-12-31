package com.yandey.kmplate.feature.privatenote.presentation.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yandey.kmplate.core.navigation.Navigator
import com.yandey.kmplate.core.presentation.mvi.ObserveEffects
import com.yandey.kmplate.core.unlock.UnlockPolicy
import com.yandey.kmplate.core.unlock.rememberUnlock
import com.yandey.kmplate.feature.privatenote.presentation.generated.resources.Res
import com.yandey.kmplate.feature.privatenote.presentation.generated.resources.privatenote_reason
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun PrivateNoteHomeEntry(navigator: Navigator) {
    val viewModel = koinViewModel<PrivateNoteHomeViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val reason = stringResource(Res.string.privatenote_reason)
    val unlock = rememberUnlock(UnlockPolicy.BIOMETRIC_OR_SCREEN_LOCK) { viewModel.onEvent(PrivateNoteHomeUiEvent.UnlockAnswered(it)) }

    LifecycleStartEffect(viewModel) {
        onStopOrDispose { viewModel.onEvent(PrivateNoteHomeUiEvent.Left) }
    }
    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            PrivateNoteHomeUiEffect.AskForOwner -> unlock.request(reason)
            PrivateNoteHomeUiEffect.GoBack -> navigator.goBack()
        }
    }

    PrivateNoteHomeScreen(state = state, onEvent = viewModel::onEvent)
}