package com.yandey.kmplate.architecture

import com.lemonappdev.konsist.api.verify.assertFalse
import com.yandey.kmplate.architecture.AppSources.code
import com.yandey.kmplate.architecture.AppSources.repoPath
import kotlin.test.Test

/**
 * ADR 0011 and the Phase 28 helpers (kmp-presentation-mvi, "Loading" and "User messages"): screens draw loading, empty and
 * error through `StatefulContent`, messages go to the app's `UserMessageController`, and ViewModels use `MviViewModel`'s
 * helpers instead of writing them again.
 */
class ScreenStateTest {
    private val viewModels by lazy { AppSources.production.filter { it.name.endsWith(VIEW_MODEL) && it.name != MVI_VIEW_MODEL } }
    private val featureScreens by lazy { AppSources.production.filter { it.repoPath.startsWith(FEATURES) && PRESENTATION in it.repoPath } }

    @Test
    fun screens_neverOwnASnackbarHost_messagesGoToTheUserMessageController() {
        featureScreens.assertFalse { file -> SNACKBAR_HOST.any { it in file.code() } }
    }

    @Test
    fun effects_neverCarryAMessage() {
        // A `ShowMessage(UiText)` effect re-implements the app's message queue for one screen.
        AppSources.production.filter { it.name.endsWith(CONTRACT) }.assertFalse { MESSAGE_EFFECT.containsMatchIn(it.code()) }
    }

    @Test
    fun viewModels_collectIntoState_neverLaunchIn() {
        viewModels.assertFalse { LAUNCH_IN in it.code() }
    }

    @Test
    fun viewModels_setBusyFlagsWithLaunchSingle_neverATryFinally() {
        viewModels.assertFalse { FINALLY.containsMatchIn(it.code()) }
    }

    private companion object {
        const val VIEW_MODEL = "ViewModel"
        const val MVI_VIEW_MODEL = "MviViewModel"
        const val CONTRACT = "Contract"
        const val FEATURES = "/feature/"
        const val PRESENTATION = "/presentation/"
        const val LAUNCH_IN = ".launchIn(viewModelScope)"
        val SNACKBAR_HOST = listOf("SnackbarHostState", "SnackbarHost(")
        val MESSAGE_EFFECT = Regex("""class \w+\([^)]*:\s*UiText\b[^)]*\)\s*:\s*\w+UiEffect""")
        val FINALLY = Regex("""\bfinally\s*\{""")
    }
}