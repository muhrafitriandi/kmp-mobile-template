#!/usr/bin/env bash
# Adds a screen to a feature: its route, entry, contract, ViewModel, screen, strings and tests.
# Usage: scripts/new-screen.sh <feature> <screen> [--with-form]
#   <feature>     an existing feature/<feature> (from new-feature.sh)
#   <screen>      one lowercase word: details -> OrdersRoute.Details, OrdersDetailsViewModel
#   --with-form   a validated form (ADR 0012) that saves through the feature's repository: domain rules, a use case that
#                 validates again, the repository command (interface, implementation, fake) and the form screen.
#                 Name such a screen after its verb: create -> CreateOrderUseCase, repository.createOrder(title).
# Run it from any directory, on a clean git tree. Navigate to the screen with navigator.goTo(<Feature>Route.<Screen>).
set -euo pipefail

usage() { sed -n '2,9p' "$0" | sed 's/^# \{0,1\}//'; exit 1; }
root="$(cd "$(dirname "$0")/.." && pwd)"
# shellcheck source=lib/scaffold.sh
. "$root/scripts/lib/scaffold.sh"

[ $# -ge 2 ] || usage
name="$1" screen_name="$2"
shift 2
with_form=0
while [ $# -gt 0 ]; do
  case "$1" in
    --with-form) with_form=1; shift ;;
    *) usage ;;
  esac
done
[[ "$screen_name" =~ ^[a-z][a-z0-9]*$ ]] || fail "<screen> must be one lowercase word (letters and digits), e.g. details"

cd "$root"
[ -d "feature/$name/presentation" ] || fail "feature/$name/presentation does not exist: generate the feature first (scripts/new-feature.sh $name)"
read_base_package

Name="$(pascal "$name")"
Screen="$(pascal "$screen_name")"
pkg="$base.feature.$name"
dir() { printf 'feature/%s/%s/src/%s/kotlin/%s' "$name" "$1" "$2" "$(printf '%s' "$pkg.$1" | tr . /)"; }
P="$(dir presentation commonMain)"
T="$(dir presentation commonTest)"
screen="$pkg.presentation.$screen_name"
res="$pkg.presentation.generated.resources"
prefix="${Name}${Screen}" # OrdersDetails
strings_dir="feature/$name/presentation/src/commonMain/composeResources"
route_file="$route_dir/${Name}Route.kt"
entries="$P/navigation/${Name}Entries.kt"
[ -e "$route_file" ] || fail "$route_file does not exist"
[ -e "$entries" ] || fail "$entries does not exist"
[ ! -e "$P/$screen_name" ] || fail "$P/$screen_name already exists"
if grep -qE "(object|class) ${Screen}([^A-Za-z0-9_]|$)" "$route_file"; then fail "${Name}Route.${Screen} already exists"; fi
grep -q "${name}Entries(navigator: Navigator)" "$entries" || fail "$entries has no ${name}Entries(navigator: Navigator)"

# --with-form saves through the feature's repository: find it and check the pieces the generated code calls.
if [ "$with_form" = 1 ]; then
  repositories="$(find "$(dir domain commonMain)/repository" -name '*Repository.kt' 2>/dev/null || true)"
  [ "$(printf '%s\n' "$repositories" | grep -c .)" = 1 ] || fail "--with-form needs exactly one repository interface in feature/$name/domain (found: ${repositories:-none})"
  repository="$repositories"
  Repo="$(basename "$repository" .kt)" # OrderRepository
  model="${Repo%Repository}"           # Order
  [ -n "$model" ] || fail "could not read the model from $repository"
  repository_impl="$(dir data commonMain)/repository/${Repo}Impl.kt"
  fake="$(dir testing commonMain)/Fake${Repo}.kt"
  error_file="$(dir domain commonMain)/model/${Name}Error.kt"
  error_mapper="$(grep -rl "fun ${Name}Error.toMessage()" "$P" 2>/dev/null | head -n 1 || true)"
  [ -e "$repository_impl" ] || fail "--with-form needs $repository_impl"
  [ -e "$fake" ] || fail "--with-form needs $fake"
  grep -q "private suspend fun command(" "$fake" || fail "$fake has no command(name) helper (the shape new-feature.sh writes)"
  [ -e "$error_file" ] || fail "--with-form needs $error_file"
  grep -q "InvalidInput(val error: ValidationError)" "$error_file" || fail "$error_file needs \"data class InvalidInput(val error: ValidationError) : ${Name}Error\" (the shape new-feature.sh writes)"
  [ -n "$error_mapper" ] || fail "--with-form needs ${Name}Error.toMessage() in feature/$name/presentation (mapper/${Name}ErrorMapper.kt)"
  command="${screen_name}${model}"     # createOrder
  UseCase="${Screen}${model}UseCase"   # CreateOrderUseCase
  Rules="${Screen}${model}Rules"       # CreateOrderRules
  [ ! -e "$(dir domain commonMain)/usecase/${UseCase}.kt" ] || fail "${UseCase} already exists"
  if grep -q "fun ${command}(" "$repository"; then fail "$Repo already has ${command}()"; fi
fi

echo "Adding screen '$screen_name' to feature '$name' ($screen${with_form:+, form})"

# --- Route and entry ---------------------------------------------------------------------------------------------------
insert_before_closing_brace "$route_file" <<EOF

    /** The ${screen_name} screen. */
    @Serializable
    data object ${Screen} : ${Name}Route
EOF
add_app_route "$Name" "$Screen"
add_import "$entries" "$screen.${prefix}Entry"
insert_after_last "$entries" "    entry<" "    entry<${Name}Route.${Screen}> { ${prefix}Entry(navigator) }"
perl -ni -e 'print unless /^\@Suppress\("UnusedParameter"\) \/\/ the first screen does not navigate yet/' "$entries"

# --- Plain screen ------------------------------------------------------------------------------------------------------
if [ "$with_form" = 0 ]; then
  add_strings "$strings_dir" new-screen.sh <<EOF
    <string name="${name}_${screen_name}_title">$Screen</string>
    <string name="${name}_${screen_name}_empty_action">Back</string>
    <string name="${name}_${screen_name}_empty_title">Nothing here yet</string>
    <string name="${name}_${screen_name}_empty_body">This screen was generated by new-screen.sh.</string>
EOF
  write "$P/$screen_name/${prefix}Contract.kt" <<EOF
package $screen

import $base.core.presentation.state.LoadState

/**
 * [content] is what the screen loads (ADR 0011): replace \`Unit\` with its UI model and fill it with \`collectIntoState\` in
 * the ViewModel. A screen with nothing to load (a form, settings) drops the [LoadState] field.
 */
internal data class ${prefix}UiState(val content: LoadState<Unit> = LoadState.Empty)

internal sealed interface ${prefix}UiEvent {
    data object Back : ${prefix}UiEvent
}

internal sealed interface ${prefix}UiEffect {
    data object NavigateBack : ${prefix}UiEffect
}
EOF
  write "$P/$screen_name/${prefix}ViewModel.kt" <<EOF
package $screen

import $base.core.presentation.mvi.MviViewModel
import org.koin.core.annotation.KoinViewModel

@KoinViewModel
internal class ${prefix}ViewModel : MviViewModel<${prefix}UiState, ${prefix}UiEvent, ${prefix}UiEffect>(${prefix}UiState()) {
    override fun onEvent(event: ${prefix}UiEvent) = when (event) {
        ${prefix}UiEvent.Back -> sendEffect(${prefix}UiEffect.NavigateBack)
    }
}
EOF
  write "$P/$screen_name/${prefix}Entry.kt" <<EOF
package $screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import $nav.Navigator
import $base.core.presentation.mvi.ObserveEffects
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun ${prefix}Entry(navigator: Navigator) {
    val viewModel = koinViewModel<${prefix}ViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()

    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            ${prefix}UiEffect.NavigateBack -> navigator.goBack()
        }
    }

    ${prefix}Screen(state = state, onEvent = viewModel::onEvent)
}
EOF
  write "$P/$screen_name/${prefix}Screen.kt" <<EOF
package $screen

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import $base.core.designsystem.component.TopBar
import $base.core.designsystem.component.TopBarDefaults
import $base.core.designsystem.icon.AppIcons
import $base.core.designsystem.layout.ScreenScaffold
import $base.core.designsystem.preview.AppPreviewWrapper
import $base.core.designsystem.preview.PreviewRtl
import $base.core.presentation.state.StatefulContent
import $res.Res
import $res.${name}_${screen_name}_empty_action
import $res.${name}_${screen_name}_empty_body
import $res.${name}_${screen_name}_empty_title
import $res.${name}_${screen_name}_title
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ${prefix}Screen(state: ${prefix}UiState, onEvent: (${prefix}UiEvent) -> Unit) {
    ScreenScaffold(
        topBar = {
            TopBar(
                title = stringResource(Res.string.${name}_${screen_name}_title),
                navigationIcon = AppIcons.ArrowBack,
                onNavigationClick = { onEvent(${prefix}UiEvent.Back) },
                navigationContentDescription = stringResource(TopBarDefaults.backContentDescription),
            )
        },
    ) { contentPadding ->
        StatefulContent(
            state = state.content,
            emptyTitle = stringResource(Res.string.${name}_${screen_name}_empty_title),
            emptyBody = stringResource(Res.string.${name}_${screen_name}_empty_body),
            emptyIcon = AppIcons.Info,
            emptyActionLabel = stringResource(Res.string.${name}_${screen_name}_empty_action),
            onEmptyAction = { onEvent(${prefix}UiEvent.Back) },
            modifier = Modifier.fillMaxSize(),
        ) {
            // The loaded content goes here: a list takes \`contentPadding\` (ScreenScaffold). While it loads, StatefulContent
            // shows ListRow placeholders; content that looks different passes \`loading = { Skeleton { shimmer -> … } }\`
            // with its own rows in their placeholder mode (\`shimmer = shimmer\`), so the skeleton lines up.
        }
    }
}

@PreviewFontScale
@PreviewLightDark
@PreviewRtl
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun ${prefix}ScreenPreview() {
    ${prefix}Screen(${prefix}UiState(), onEvent = {})
}
EOF
  write "$T/$screen_name/${prefix}ViewModelTest.kt" <<EOF
package $screen

import $base.core.testing.viewmodel.runViewModelTest
import $base.core.testing.viewmodel.test
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class ${prefix}ViewModelTest {
    @Test
    fun back_navigatesBack() = runViewModelTest {
        val vm = ${prefix}ViewModel()

        vm.test {
            vm.onEvent(${prefix}UiEvent.Back)
            effects.awaitItem() shouldBe ${prefix}UiEffect.NavigateBack
        }
    }
}
EOF
  write "$T/$screen_name/${prefix}UiTest.kt" <<EOF
package $screen

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import $base.core.designsystem.component.TopBarDefaults
import $base.core.designsystem.theme.AppTheme
import $base.core.testing.ui.checkInEveryUserSetting
import $base.core.testing.ui.enablePlatformAccessibilityChecks
import $res.Res
import $res.${name}_${screen_name}_empty_title
import io.kotest.matchers.shouldBe
import org.jetbrains.compose.resources.getString
import kotlin.test.Test

/** On a device and the iOS simulator (\`*UiTest\` never runs on the host JVM). */
@OptIn(ExperimentalTestApi::class)
class ${prefix}UiTest {
    @Test
    fun everyState_worksWithTheUsersSettings() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        checkInEveryUserSetting {
            sample("start") { ${prefix}ScreenPreview() }
        }
    }

    @Test
    fun theEmptyState_isShown_andBackIsSent() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val events = mutableListOf<${prefix}UiEvent>()
        setContent { AppTheme(dynamicColor = false) { ${prefix}Screen(${prefix}UiState(), onEvent = { events += it }) } }

        onNodeWithText(getString(Res.string.${name}_${screen_name}_empty_title)).assertIsDisplayed()
        onNodeWithContentDescription(getString(TopBarDefaults.backContentDescription)).performClick()

        events shouldBe listOf(${prefix}UiEvent.Back)
    }
}
EOF
  format_sources
  cat <<EOF

Added ${Name}Route.${Screen} and feature/$name/presentation/.../$screen_name. Open it with navigator.goTo(${Name}Route.${Screen}).
EOF
  exit 0
fi

# --- Form screen: domain -----------------------------------------------------------------------------------------------
D="$(dir domain commonMain)"
modelVar="$(printf '%s' "${model:0:1}" | tr '[:upper:]' '[:lower:]')${model:1}"
write "$D/validation/${Rules}.kt" <<EOF
package $pkg.domain.validation

import $base.core.common.validation.Normalize
import $base.core.common.validation.Rules
import $base.core.common.validation.ValidationError
import $base.core.common.validation.Validator
import $base.core.common.validation.length
import $base.core.common.validation.required
import $base.core.common.validation.then

/**
 * The $screen_name form's rules, written once: the form validates with them as the user types, \`${UseCase}\` again before
 * saving (kmp-form-validation). Add a rule per input, and the feature's own rule errors next to \`${Name}Error\`.
 */
object ${Rules} {
    const val TITLE_MAX_LENGTH = 80

    /** Trimmed first, so \`"  Lunch "\` is saved as \`"Lunch"\`. */
    val title: Validator<String, String, ValidationError> = Normalize.trim() then Rules.required() then Rules.length(max = TITLE_MAX_LENGTH)
}
EOF
write "$D/usecase/${UseCase}.kt" <<EOF
package $pkg.domain.usecase

import $base.core.common.result.EmptyResult
import $base.core.common.result.flatMap
import $base.core.common.result.mapError
import $pkg.domain.model.${Name}Error
import $pkg.domain.repository.${Repo}
import $pkg.domain.validation.${Rules}
import org.koin.core.annotation.Factory

/** Validates the input again with the same [${Rules}] the form used (the form is for the user; this is the guarantee), then saves it. */
@Factory
class ${UseCase}(private val repository: ${Repo}) {
    suspend operator fun invoke(title: String): EmptyResult<${Name}Error> =
        ${Rules}.title.validate(title).mapError { ${Name}Error.InvalidInput(it) }.flatMap { valid -> repository.${command}(valid) }
}
EOF
write "$(dir domain commonTest)/usecase/${UseCase}Test.kt" <<EOF
package $pkg.domain.usecase

import $base.core.common.result.Result
import $base.core.common.validation.ValidationError
import $pkg.domain.model.${Name}Error
import $pkg.domain.validation.${Rules}
import $pkg.testing.Fake${Repo}
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class ${UseCase}Test {
    private val repository = Fake${Repo}()
    private val ${command} = ${UseCase}(repository)

    @Test
    fun aBlankTitle_isRejected_andNothingIsSaved() = runTest {
        ${command}("   ") shouldBe Result.Failure(${Name}Error.InvalidInput(ValidationError.Required))
        repository.calls shouldBe emptyList()
    }

    @Test
    fun aTooLongTitle_isRejected() = runTest {
        val max = ${Rules}.TITLE_MAX_LENGTH

        ${command}("x".repeat(max + 1)) shouldBe Result.Failure(${Name}Error.InvalidInput(ValidationError.TooLong(max)))
    }

    @Test
    fun aValidTitle_isSavedTrimmed() = runTest {
        ${command}("  Lunch ") shouldBe Result.Success(Unit)
        repository.calls shouldBe listOf("${command}(Lunch)")
    }
}
EOF
# The repository command: interface, implementation, fake.
add_import "$repository" "$base.core.common.result.EmptyResult"
add_import "$repository" "$pkg.domain.model.${Name}Error"
insert_before_closing_brace "$repository" <<EOF

    /** Saves a new $modelVar from the $screen_name form; [title] is already validated. */
    suspend fun ${command}(title: String): EmptyResult<${Name}Error>
EOF
add_import "$repository_impl" "$base.core.common.result.EmptyResult"
add_import "$repository_impl" "$base.core.common.result.Result"
add_import "$repository_impl" "$pkg.domain.model.${Name}Error"
if grep -q "private val ${name} = MutableStateFlow<List<${model}>>" "$repository_impl"; then
  # The in-memory list new-feature.sh writes: the new row shows up on the list screen right away.
  add_import "$repository_impl" "kotlinx.coroutines.flow.update"
  add_import "$repository_impl" "$pkg.domain.model.${model}"
  insert_before_closing_brace "$repository_impl" <<EOF

    override suspend fun ${command}(title: String): EmptyResult<${Name}Error> {
        ${name}.update { rows -> rows + ${model}(id = (rows.maxOfOrNull { it.id } ?: 0) + 1, title = title) }
        return Result.Success(Unit)
    }
EOF
else
  insert_before_closing_brace "$repository_impl" <<EOF

    /** Send it to the backend here (a remote data source), then store it locally (kmp-data-layer). */
    override suspend fun ${command}(title: String): EmptyResult<${Name}Error> = Result.Success(Unit)
EOF
fi
# Inside the fake's class body: before its companion object, or its closing brace.
if grep -q "^    companion object" "$fake"; then
  insert_after "$fake" "    override suspend fun refresh() = command(REFRESH)" "
    override suspend fun ${command}(title: String) = command(\"${command}(\$title)\")"
else
  insert_before_closing_brace "$fake" <<EOF

    override suspend fun ${command}(title: String) = command("${command}(\$title)")
EOF
fi

# --- Form screen: presentation -----------------------------------------------------------------------------------------
add_strings "$strings_dir" new-screen.sh <<EOF
    <string name="${name}_${screen_name}_title">$Screen</string>
    <string name="${name}_${screen_name}_title_label">Title</string>
    <string name="${name}_${screen_name}_submit">Save</string>
    <string name="${name}_${screen_name}_saving">Saving…</string>
    <string name="${name}_${screen_name}_saved">Saved</string>
EOF
Field="${prefix}Field"
write "$P/$screen_name/${prefix}Form.kt" <<EOF
package $screen

import $base.core.presentation.form.ErrorDisplay
import $base.core.presentation.form.FormSchema
import $pkg.domain.validation.${Rules}
import org.koin.core.annotation.Factory

internal enum class ${Field} { TITLE }

/**
 * The form, declared once from the domain's [${Rules}] (kmp-form-validation): its fields and the rule of each. Errors show
 * once a field is left ([ErrorDisplay.AfterBlur]) and on every field at the first submit.
 */
@Factory
internal class ${prefix}Form {
    val schema = FormSchema<${Field}>(ErrorDisplay.AfterBlur)
    val title = schema.text(${Field}.TITLE, ${Rules}.title)
}
EOF
write "$P/$screen_name/${prefix}Contract.kt" <<EOF
package $screen

import $base.core.presentation.form.FormState

/**
 * A form has no loading phase: no \`LoadState\` (ADR 0011). [FormState.submitting] is the busy flag. [confirmingDiscard]:
 * Back on an edited form asks first (kmp-form-validation, "Unsaved changes").
 */
internal data class ${prefix}UiState(
    val form: FormState<${Field}>,
    val confirmingDiscard: Boolean = false,
)

internal sealed interface ${prefix}UiEvent {
    data class FieldChanged(
        val field: ${Field},
        val text: String,
    ) : ${prefix}UiEvent

    data class FieldBlurred(val field: ${Field}) : ${prefix}UiEvent

    data object Submit : ${prefix}UiEvent

    /** The top bar's back button, system back and the iOS swipe: asks first while the form is edited. */
    data object Back : ${prefix}UiEvent

    data object DiscardChanges : ${prefix}UiEvent

    data object KeepEditing : ${prefix}UiEvent
}

internal sealed interface ${prefix}UiEffect {
    /** Moves focus to the first field the user has to fix. */
    data class Focus(val field: ${Field}) : ${prefix}UiEffect

    data object NavigateBack : ${prefix}UiEffect
}
EOF
write "$P/$screen_name/${prefix}ViewModel.kt" <<EOF
package $screen

import $base.core.common.result.fold
import $base.core.presentation.form.SubmitAttempt
import $base.core.presentation.form.attemptSubmit
import $base.core.presentation.form.onBlur
import $base.core.presentation.form.onChange
import $base.core.presentation.form.withFieldErrors
import $base.core.presentation.message.UserMessageController
import $base.core.presentation.mvi.MviViewModel
import $base.core.presentation.text.UiText
import $pkg.domain.model.${Name}Error
import $pkg.domain.usecase.${UseCase}
import $pkg.presentation.mapper.toMessage
import $res.Res
import $res.${name}_${screen_name}_saved
import org.koin.core.annotation.KoinViewModel

/**
 * Every change goes through the form's reducers; a submit either focuses the first field to fix or hands the parsed values
 * to [${UseCase}]. Saved: a message, and the screen closes.
 */
@KoinViewModel
internal class ${prefix}ViewModel(
    private val inputs: ${prefix}Form,
    private val ${command}: ${UseCase},
    private val messages: UserMessageController,
) : MviViewModel<${prefix}UiState, ${prefix}UiEvent, ${prefix}UiEffect>(${prefix}UiState(form = inputs.schema.initialState())) {
    private val schema = inputs.schema

    override fun onEvent(event: ${prefix}UiEvent) = when (event) {
        is ${prefix}UiEvent.FieldChanged -> updateState { copy(form = form.onChange(schema, event.field, event.text)) }
        is ${prefix}UiEvent.FieldBlurred -> updateState { copy(form = form.onBlur(schema, event.field)) }
        ${prefix}UiEvent.Submit -> submit()
        ${prefix}UiEvent.Back -> if (state.value.form.edited) updateState { copy(confirmingDiscard = true) } else sendEffect(${prefix}UiEffect.NavigateBack)
        ${prefix}UiEvent.DiscardChanges -> {
            updateState { copy(confirmingDiscard = false) }
            sendEffect(${prefix}UiEffect.NavigateBack)
        }
        ${prefix}UiEvent.KeepEditing -> updateState { copy(confirmingDiscard = false) }
    }

    private fun submit() {
        when (val attempt = state.value.form.attemptSubmit(schema)) {
            is SubmitAttempt.Blocked -> {
                updateState { copy(form = attempt.state) }
                attempt.firstInvalidField?.let { sendEffect(${prefix}UiEffect.Focus(it)) }
            }

            is SubmitAttempt.Ready -> {
                updateState { copy(form = attempt.state) }
                save(attempt.values[inputs.title])
            }
        }
    }

    private fun save(title: String) {
        launchSingle(Work.SAVE, busy = { copy(form = form.copy(submitting = it)) }) {
            ${command}(title).fold(
                onSuccess = {
                    messages.post(UiText.Resource(Res.string.${name}_${screen_name}_saved))
                    sendEffect(${prefix}UiEffect.NavigateBack)
                },
                onFailure = ::showFailure,
            )
        }
    }

    /** A rejected input goes back on its field (and gets focus); anything else is a message over the form. */
    private fun showFailure(error: ${Name}Error) {
        if (error is ${Name}Error.InvalidInput) {
            updateState { copy(form = form.withFieldErrors(mapOf(${Field}.TITLE to schema.messageFor(error.error)))) }
            sendEffect(${prefix}UiEffect.Focus(${Field}.TITLE))
        } else {
            messages.post(error.toMessage())
        }
    }

    private enum class Work { SAVE }
}
EOF
write "$P/$screen_name/${prefix}Entry.kt" <<EOF
package $screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import $nav.Navigator
import $base.core.presentation.form.rememberFormFocus
import $base.core.presentation.mvi.ObserveEffects
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun ${prefix}Entry(navigator: Navigator) {
    val viewModel = koinViewModel<${prefix}ViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val focus = rememberFormFocus<${Field}>()

    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            is ${prefix}UiEffect.Focus -> focus.focus(effect.field)
            ${prefix}UiEffect.NavigateBack -> navigator.goBack()
        }
    }

    ${prefix}Screen(state = state, onEvent = viewModel::onEvent, focus = focus)
}
EOF
write "$P/$screen_name/${prefix}Screen.kt" <<EOF
package $screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import $base.core.designsystem.component.LoadingOverlay
import $base.core.designsystem.component.PillButton
import $base.core.designsystem.component.TopBar
import $base.core.designsystem.component.TopBarDefaults
import $base.core.designsystem.icon.AppIcons
import $base.core.designsystem.layout.ScreenScaffold
import $base.core.designsystem.preview.AppPreviewWrapper
import $base.core.designsystem.preview.PreviewRtl
import $base.core.designsystem.theme.Spacing
import $base.core.presentation.form.FormFocus
import $base.core.presentation.form.FormInputField
import $base.core.presentation.form.UnsavedChangesGuard
import $base.core.presentation.form.rememberFormFocus
import $pkg.domain.validation.${Rules}
import $res.Res
import $res.${name}_${screen_name}_saving
import $res.${name}_${screen_name}_submit
import $res.${name}_${screen_name}_title
import $res.${name}_${screen_name}_title_label
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ${prefix}Screen(
    state: ${prefix}UiState,
    onEvent: (${prefix}UiEvent) -> Unit,
    focus: FormFocus<${Field}>,
) {
    val submit = { onEvent(${prefix}UiEvent.Submit) }
    ScreenScaffold(
        topBar = {
            TopBar(
                title = stringResource(Res.string.${name}_${screen_name}_title),
                navigationIcon = AppIcons.ArrowBack,
                onNavigationClick = { onEvent(${prefix}UiEvent.Back) },
                navigationContentDescription = stringResource(TopBarDefaults.backContentDescription),
            )
        },
    ) { contentPadding ->
        Box(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(contentPadding).padding(Spacing.L),
                verticalArrangement = Arrangement.spacedBy(Spacing.M),
            ) {
                FormInputField(
                    field = state.form[${Field}.TITLE],
                    onValueChange = { onEvent(${prefix}UiEvent.FieldChanged(${Field}.TITLE, it)) },
                    onBlur = { onEvent(${prefix}UiEvent.FieldBlurred(${Field}.TITLE)) },
                    label = stringResource(Res.string.${name}_${screen_name}_title_label),
                    maxLength = ${Rules}.TITLE_MAX_LENGTH,
                    imeAction = ImeAction.Done,
                    onImeAction = submit,
                    focusRequester = focus.requester(${Field}.TITLE),
                    modifier = Modifier.fillMaxWidth(),
                )
                PillButton(
                    text = stringResource(Res.string.${name}_${screen_name}_submit),
                    onClick = submit,
                    enabled = state.form.canSubmit,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            LoadingOverlay(visible = state.form.submitting, message = stringResource(Res.string.${name}_${screen_name}_saving))
        }
    }
    UnsavedChangesGuard(
        edited = state.form.edited,
        asking = state.confirmingDiscard,
        onBack = { onEvent(${prefix}UiEvent.Back) },
        onDiscard = { onEvent(${prefix}UiEvent.DiscardChanges) },
        onKeepEditing = { onEvent(${prefix}UiEvent.KeepEditing) },
    )
}

@PreviewFontScale
@PreviewLightDark
@PreviewRtl
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun ${prefix}ScreenPreview() {
    ${prefix}Screen(${prefix}UiState(form = ${prefix}Form().schema.initialState()), onEvent = {}, focus = rememberFormFocus())
}
EOF
write "$T/$screen_name/${prefix}ViewModelTest.kt" <<EOF
package $screen

import $base.core.common.result.DataError
import $base.core.common.result.Result
import $base.core.presentation.error.toMessage
import $base.core.presentation.message.UserMessage
import $base.core.presentation.message.UserMessageController
import $base.core.testing.viewmodel.runViewModelTest
import $base.core.testing.viewmodel.test
import $pkg.domain.model.${Name}Error
import $pkg.domain.usecase.${UseCase}
import $pkg.testing.Fake${Repo}
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlin.test.Test

class ${prefix}ViewModelTest {
    private val repository = Fake${Repo}()
    private val messages = UserMessageController()

    private fun viewModel() = ${prefix}ViewModel(${prefix}Form(), ${UseCase}(repository), messages)

    @Test
    fun submittingNothing_showsTheError_focusesTheField_andSavesNothing() = runViewModelTest {
        val vm = viewModel()

        vm.test {
            vm.onEvent(${prefix}UiEvent.Submit)
            effects.awaitItem() shouldBe ${prefix}UiEffect.Focus(${Field}.TITLE)
        }

        vm.state.value.form[${Field}.TITLE].visibleError.shouldNotBeNull()
        repository.calls shouldBe emptyList()
    }

    @Test
    fun aValidTitle_isSavedTrimmed_thenTheScreenCloses() = runViewModelTest {
        val vm = viewModel()

        vm.test {
            vm.onEvent(${prefix}UiEvent.FieldChanged(${Field}.TITLE, "  Lunch "))
            vm.onEvent(${prefix}UiEvent.Submit)
            effects.awaitItem() shouldBe ${prefix}UiEffect.NavigateBack
        }

        repository.calls shouldBe listOf("${command}(Lunch)")
        messages.current.first().shouldNotBeNull()
    }

    @Test
    fun backOnAnEditedForm_asksFirst_andLeavesOnlyOnDiscard() = runViewModelTest {
        val vm = viewModel()

        vm.test {
            vm.onEvent(${prefix}UiEvent.Back) // nothing typed: leaves at once
            effects.awaitItem() shouldBe ${prefix}UiEffect.NavigateBack

            vm.onEvent(${prefix}UiEvent.FieldChanged(${Field}.TITLE, "Lunch"))
            vm.onEvent(${prefix}UiEvent.Back)
            states.expectMostRecentItem().confirmingDiscard shouldBe true
            vm.onEvent(${prefix}UiEvent.KeepEditing)
            effects.expectNoEvents()

            vm.onEvent(${prefix}UiEvent.Back)
            vm.onEvent(${prefix}UiEvent.DiscardChanges)
            effects.awaitItem() shouldBe ${prefix}UiEffect.NavigateBack
        }
    }

    @Test
    fun aFailedSave_isAMessage_andTheFormStays() = runViewModelTest {
        repository.nextResult = Result.Failure(${Name}Error.Data(DataError.Network.NO_INTERNET))
        val vm = viewModel()

        vm.test {
            vm.onEvent(${prefix}UiEvent.FieldChanged(${Field}.TITLE, "Lunch"))
            vm.onEvent(${prefix}UiEvent.Submit)
            effects.expectNoEvents()
        }

        messages.current.first() shouldBe UserMessage(DataError.Network.NO_INTERNET.toMessage())
        vm.state.value.form.submitting shouldBe false
        vm.state.value.form[${Field}.TITLE].text shouldBe "Lunch"
    }
}
EOF
write "$T/$screen_name/${prefix}UiTest.kt" <<EOF
package $screen

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import $base.core.designsystem.component.TopBarDefaults
import $base.core.designsystem.theme.AppTheme
import $base.core.presentation.form.onChange
import $base.core.presentation.form.rememberFormFocus
import $base.core.presentation.form.UnsavedChangesGuardDefaults
import $base.core.testing.ui.checkInEveryUserSetting
import $base.core.testing.ui.enablePlatformAccessibilityChecks
import $res.Res
import $res.${name}_${screen_name}_submit
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.shouldBe
import org.jetbrains.compose.resources.getString
import kotlin.test.Test

/** On a device and the iOS simulator (\`*UiTest\` never runs on the host JVM). */
@OptIn(ExperimentalTestApi::class)
class ${prefix}UiTest {
    private val schema = ${prefix}Form().schema

    @Test
    fun everyState_worksWithTheUsersSettings() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        checkInEveryUserSetting {
            sample("start") { ${prefix}ScreenPreview() }
        }
    }

    @Test
    fun typing_sendsTheText() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val events = mutableListOf<${prefix}UiEvent>()
        setContent {
            AppTheme(dynamicColor = false) { ${prefix}Screen(${prefix}UiState(form = schema.initialState()), onEvent = { events += it }, focus = rememberFormFocus()) }
        }

        onNode(hasSetTextAction()).performTextInput("Lunch")

        events shouldContain ${prefix}UiEvent.FieldChanged(${Field}.TITLE, "Lunch")
    }

    @Test
    fun aValidForm_submits_andBackIsSent() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val events = mutableListOf<${prefix}UiEvent>()
        val valid = schema.initialState(text = mapOf(${Field}.TITLE to "Lunch"))
        setContent { AppTheme(dynamicColor = false) { ${prefix}Screen(${prefix}UiState(form = valid), onEvent = { events += it }, focus = rememberFormFocus()) } }

        onNodeWithText(getString(Res.string.${name}_${screen_name}_submit)).performClick()
        onNodeWithContentDescription(getString(TopBarDefaults.backContentDescription)).performClick()

        events shouldBe listOf(${prefix}UiEvent.Submit, ${prefix}UiEvent.Back)
    }

    @Test
    fun theDiscardDialog_keepsEditingOrDiscards() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val events = mutableListOf<${prefix}UiEvent>()
        val edited = schema.initialState().onChange(schema, ${Field}.TITLE, "Lunch")
        setContent {
            AppTheme(dynamicColor = false) {
                ${prefix}Screen(${prefix}UiState(form = edited, confirmingDiscard = true), onEvent = { events += it }, focus = rememberFormFocus())
            }
        }

        onNodeWithText(getString(UnsavedChangesGuardDefaults.keepEditingText)).performClick()
        onNodeWithText(getString(UnsavedChangesGuardDefaults.discardText)).performClick()

        events shouldBe listOf(${prefix}UiEvent.KeepEditing, ${prefix}UiEvent.DiscardChanges)
    }
}
EOF

format_sources
cat <<EOF

Added ${Name}Route.${Screen} with a form: ${Rules} and ${UseCase} (domain), ${Repo}.${command}() (interface, implementation,
fake) and feature/$name/presentation/.../$screen_name. Open it with navigator.goTo(${Name}Route.${Screen}).
Add an input: a rule in ${Rules}, a ${Field} entry, a schema field in ${prefix}Form and a FormInputField (kmp-form-validation).
EOF