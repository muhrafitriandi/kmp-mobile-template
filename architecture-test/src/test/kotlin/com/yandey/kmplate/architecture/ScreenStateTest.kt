package com.yandey.kmplate.architecture

import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import com.lemonappdev.konsist.api.verify.assertFalse
import com.yandey.kmplate.architecture.AppSources.code
import com.yandey.kmplate.architecture.AppSources.repoPath
import io.kotest.matchers.collections.shouldBeEmpty
import kotlin.test.Test

/**
 * ADR 0011 and the Phase 28 helpers (kmp-presentation-mvi, "Loading" and "User messages"): screens draw loading, empty and
 * error through `StatefulContent`, messages go to the app's `UserMessageController`, and ViewModels use `MviViewModel`'s
 * helpers instead of writing them again. ADR 0012: a form's fields and errors are a `FormState`.
 */
class ScreenStateTest {
    private val viewModels by lazy { AppSources.production.filter { it.name.endsWith(VIEW_MODEL) && it.name != MVI_VIEW_MODEL } }
    private val featureScreens by lazy { AppSources.production.filter { it.repoPath.startsWith(FEATURES) && PRESENTATION in it.repoPath } }

    @Test
    fun screens_neverOwnASnackbarHost_messagesGoToTheUserMessageController() {
        featureScreens.assertFalse { file -> SNACKBAR_HOST.any { it in file.code() } }
    }

    @Test
    fun everyPreview_isCheckedWithTheUsersSettings() {
        // Large text, the dark theme, right to left, a narrow window (kmp-ui-testing, "Users' settings").
        val checked = AppSources.all.filter { it.name.endsWith(UI_TEST) }.joinToString("\n") { it.code() }
        AppSources.production
            .filter { file -> PREVIEW_MODULES.any { file.repoPath.startsWith(it) } }
            .flatMap { file -> PREVIEW.findAll(file.code()).map { it.groupValues[1] } }
            .filterNot { "{ $it() }" in checked }
            .shouldBeEmpty()
    }

    @Test
    fun effects_neverCarryAMessage() {
        // A `ShowMessage(UiText)` effect re-implements the app's message queue for one screen.
        AppSources.production.filter { it.name.endsWith(CONTRACT) }.assertFalse { MESSAGE_EFFECT.containsMatchIn(it.code()) }
    }

    @Test
    fun aPlainMessage_isPostedAsItsText() {
        // `post(text)` is `post(UserMessage(text))`: the wrapper is only for an action or a duration.
        AppSources.production.assertFalse { WRAPPED_TEXT.containsMatchIn(it.code()) }
    }

    @Test
    fun viewModels_collectIntoState_neverLaunchIn() {
        viewModels.assertFalse { LAUNCH_IN in it.code() }
    }

    @Test
    fun viewModels_setBusyFlagsWithLaunchSingle_neverATryFinally() {
        viewModels.assertFalse { FINALLY.containsMatchIn(it.code()) }
    }

    @Test
    fun uiStates_holdTheirContentInALoadState_neverAHandRolledLoadingOrErrorFlag() {
        // ADR 0011: the main content's loading, empty and error states are one LoadState. Flags for secondary work
        // (isRefreshing, isLoadingMore, submitting) sit next to it.
        AppSources.productionClasses
            .filter { it.name.endsWith(UI_STATE) }
            .assertFalse { state -> state.stateFields().any { it.name in HAND_ROLLED_LOAD_STATE } }
    }

    @Test
    fun uiStates_keepFieldErrorsInAFormState_neverNextToTheirInput() {
        // ADR 0012: a field's input and its error are one FieldState in a FormState, not `email: String` + `emailError`.
        AppSources.productionClasses
            .filter { it.name.endsWith(UI_STATE) }
            .assertFalse { state ->
                val fields = state.stateFields()
                val inputs = fields.filter { it.type.text == STRING }.map { it.name }
                fields.any { field -> field.name.endsWith(ERROR) && field.name.removeSuffix(ERROR) in inputs }
            }
    }

    private fun KoClassDeclaration.stateFields() = primaryConstructor?.parameters.orEmpty()

    private companion object {
        const val UI_STATE = "UiState"
        const val STRING = "String"
        const val ERROR = "Error"
        val HAND_ROLLED_LOAD_STATE = setOf("isLoading", "loading", "error", "errorMessage", "isError", "isEmpty")
        const val VIEW_MODEL = "ViewModel"
        const val MVI_VIEW_MODEL = "MviViewModel"
        const val CONTRACT = "Contract"

        /** `post(UserMessage(<one argument>))`: one level of nested calls inside, no second argument. */
        val WRAPPED_TEXT = Regex("""\.post\(\s*UserMessage\(([^(),]|\([^()]*\))*\)\s*\)""")
        const val FEATURES = "/feature/"
        const val UI_TEST = "UiTest"
        val PREVIEW_MODULES = listOf("/core/", FEATURES)
        val PREVIEW = Regex("""@PreviewWrapper\(AppPreviewWrapper::class\)\s*(?:@\w+(?:\([^)]*\))?\s*)*(?:\w+ )?fun (\w+)\(""")
        const val PRESENTATION = "/presentation/"
        const val LAUNCH_IN = ".launchIn(viewModelScope)"
        val SNACKBAR_HOST = listOf("SnackbarHostState", "SnackbarHost(")
        val MESSAGE_EFFECT = Regex("""class \w+\([^)]*:\s*UiText\b[^)]*\)\s*:\s*\w+UiEffect""")
        val FINALLY = Regex("""\bfinally\s*\{""")
    }
}