---
name: kmp-form-validation
description: |
  Forms and input validation for this KMP (Android + iOS) project - typed rules in the domain (Validator, Rules, Normalize, ValidationError in core:common, combined with then/and/all), the use case validating again, FormSchema / FormState / FieldState and pure reducers in core:presentation, cross-field rules, ErrorDisplay, canSubmit and validatedValues(), one FieldChanged event, default messages per ValidationError, errors in InputField / PasswordField, backend field errors (DataError.Api) on the right input, string names, and the live registration sample. Use it when building a form, a login/register/profile screen, a validator or a field error, or showing server validation errors. Trigger on "form", "validation", "validator", "Validator", "Rules", "FormSchema", "FormState", "field error", "FormField", "ValidationResult", "isValid", "canSubmit", "required field", "submit button", "FieldChanged", "cross-field", "confirm password", "isError", "server validation error", "unsaved changes", or "VALIDATION_ERROR".
---

# KMP Forms & Validation

Validation **rules** are domain logic, so they return typed errors: generic rules in `core:common`, a form's rules in `feature:<name>:domain`. Turning those errors into text and showing them is presentation: `FormSchema` / `FormState` in `core:presentation`, the screen's state, ViewModel and messages in `feature:<name>:presentation`. Everything is `commonMain` and runs on Android and iOS. This skill connects the two halves. Decision: [ADR 0012](../../../docs/adr/0012-validation-architecture.md).

> For which layer owns what, see **kmp-clean-architecture**; for `Result`, `Error`, `DataError.Api` and feature errors, **kmp-error-handling**; for the Contract, `MviViewModel`, `UiText` and process death, **kmp-presentation-mvi**; for the `InputField` / `PasswordField` components and the string naming rule, **kmp-compose-components**; for testing validators and ViewModels, **kmp-unit-testing**; for testing error rendering, **kmp-ui-testing**.

Rules in this skill carry a level, so you know which ones are negotiable:

| Tag | Meaning |
|---|---|
| **[Kotlin]** | General Kotlin / form-UX practice: true in any codebase |
| **[Compose]** | How the screen shows the state |
| **[Project]** | A mandatory rule of this project, enforced by `RulesTest` (the rules), Konsist `LayerTest` in `:architecture-test` (no Compose or resources in the domain), otherwise checked in review |

How to read its examples:
- **`(live code)`** marks `core:common`'s `validation/` and `core:presentation`'s `form/`, which every project keeps, and the **registration sample** (`feature/registration`, opened from the articles list): the reference form, with its rules, async check, submit and confirmation. Copy its shape; a project may delete it once it has its own form.
- The sample has no backend: a local stand-in answers the way one would, so [Backend field errors](#backend-field-errors) is live code too. Swap the stand-in for a remote data source on `safeApiCall`, and nothing above it changes.

---

## Principles

- **[Project] Rules are domain and return typed errors, never text.** No `UiText`, `StringResource` or Compose in a validator ([Rules](#rules-domain)).
- **[Kotlin] Parse, don't validate.** A rule returns the parsed value; what gets submitted is `validatedValues()`. Rules chain with `then`, and the first failure wins.
- **[Kotlin] No error before the user acts.** The form's `ErrorDisplay` decides when (after submit by default), then errors stay live ([When errors show](#when-errors-show)).
- **[Project] The use case validates again.** The ViewModel's validation is for user experience; the use case's is the guarantee.
- **[Compose] Composables never decide validity.** The state already carries each field's error ([Messages](#messages)).

---

## Rules (domain)

A rule is a `Validator`: it takes the input and returns the **parsed** value or a typed error ("parse, don't validate", [ADR 0012](../../../docs/adr/0012-validation-architecture.md)). The building blocks live in `core:common`, `validation/`:

```kotlin
// core/common — validation/Validator.kt (live code, abridged: imports, the other combinators)
fun interface Validator<in I, out O, out E : Error> {
    fun validate(input: I): Result<O, E>
}

/** Pipes this rule's output into [next]: parse, then check the parsed value. The first failure wins. */
infix fun <I, M, O, E : Error> Validator<I, M, E>.then(next: Validator<M, O, E>): Validator<I, O, E> = Validator { input -> validate(input).flatMap(next::validate) }
```

| Piece | What it gives |
|---|---|
| Combinators | `then` (pipe into the parsed value), `and` (same input, first failure wins), `all(…)` (same input, every failure in `AllFailed`: a password checklist), `optional()` (blank passes as `null`), `map`, `mapError` |
| `Rules` | presence `required()`, `present()`; text `length(min, max)`, `matches(regex)`, `email()`, `digitsOnly()`; numbers `int()`, `decimal()`, then `atLeast`, `atMost`, `between`; dates `date()`, `before`, `after`, `minAge(years, clock)`; choices `checked()`, `oneOf`, `sameAs`; escape hatch `rule(error) { predicate }` |
| `Normalize` | validators that never fail, chained first: `trim()`, `collapseSpaces()`, `lowercase()`, `digits()` (drops a mask), `number(decimalSeparator, groupingSeparator)` |
| `ValidationError` | one sealed error per generic rule, each carrying its limit (`TooShort(min)`, `TooSmall(min)`, `TooYoung(minYears)`, …), with one default message in `core:presentation` |
| `AsyncValidator` | the interface for I/O checks (username taken), returning `AsyncValidation`: `Valid`, `Invalid(error)` or `Unavailable(cause)`, which is never "invalid" |

A form names its rules once, in the feature's domain, and both the ViewModel and the use case use these values:

```kotlin
// feature/registration/domain — validation/RegistrationRules.kt (live code, abridged: KDoc, the email and password rules)
object RegistrationRules {
    const val USERNAME_MIN_LENGTH = 8
    const val USERNAME_MAX_LENGTH = 20
    const val MIN_AGE = 18
    const val MAX_AGE = 120

    val username: Validator<String, String, Error> = Normalize.trim() then
        Normalize.lowercase() then
        Rules.required() then
        Rules.length(min = USERNAME_MIN_LENGTH, max = USERNAME_MAX_LENGTH) then
        Rules.rule(ProfileRuleError.UsernameCharacters) { name -> name.all { it in 'a'..'z' || it in '0'..'9' || it == '_' || it == '.' } }

    val age: Validator<Int, Int, ValidationError> = Rules.between(MIN_AGE, MAX_AGE)
    val ageText: Validator<String, Int, ValidationError> = Normalize.trim() then Rules.required() then Rules.int() then age
}
```

- **[Project]** Two rules for one input when the use case takes a parsed value: `ageText` (what the form types) ends in `age` (what `CreateProfileUseCase` checks again on the `Int`).
- **[Project]** A rule only this form has is `Rules.rule(error) { … }` with the feature's own sealed error (`ProfileRuleError`), next to the rules.

- **[Kotlin]** Lengths are **the characters a user sees in the trimmed value**: surrounding spaces never satisfy a minimum, and an emoji, a flag, a family emoji or a letter with accents is one. The same text can be many more bytes, so the backend's own limit has to leave room.
- **[Kotlin]** `required()` also rejects invisible-only text (zero-width spaces, direction marks), which `isBlank()` lets through. Parsers (`int()`, `decimal()`, `date()`) read the trimmed text and never wrap around: an `Int` overflow is `TooLarge(Int.MAX_VALUE)`.
- **[Project]** Each rule is an extension on the `Rules` object, one file per kind (`Rules.kt`, `TextRules.kt`, `NumberRules.kt`, `DateRules.kt`): call it as `Rules.int()` and import it (`core.common.validation.int`).
- **[Project]** Text rules return the input unchanged: put `Normalize.trim()` first when the trimmed value is what gets submitted.
- **[Project]** The use case that submits the form **validates again** with the same rule values before calling the repository.
- **[Project]** Rules never return text: no `UiText`, no `StringResource`, no Compose in the domain (Konsist `LayerTest`).
- **[Kotlin]** No rule registries or `Map<FieldKey, List<Validator<Any>>>`: every rule is typed and needs no casts.
- **[Project]** A new generic rule is one function in `Rules`, one `ValidationError` case and one default message, with rows in `RulesTest`. A rule only one form needs is `Rules.rule(error) { … }` with the form's own error, in that form's domain.
- **[Project]** Test a rule table-style with `core:testing`'s `shouldAccept` / `shouldReject` / `assertValid` / `assertInvalid`, and run the `AdversarialInputs` groups that apply to the field.

---

## Form state (`core:presentation`, `form/`)

A form is declared once as a `FormSchema<K>`, where `K` is the screen's field enum. Each field gets its rule; the schema hands back a typed `Field<K, O>` handle for the parsed output:

```kotlin
// feature/registration/presentation — create/RegistrationForm.kt (live code, abridged: KDoc)
internal enum class RegistrationField { USERNAME, EMAIL, AGE, COUNTRY, PASSWORD, CONFIRM_PASSWORD }

@Factory
internal class RegistrationForm(usernameAvailability: UsernameAvailability) {
    val schema = FormSchema<RegistrationField>(ErrorDisplay.AfterBlur, messages = ::registrationMessage)
    val username = schema.text(RegistrationField.USERNAME, RegistrationRules.username, async = usernameAvailability)
    val email = schema.text(RegistrationField.EMAIL, RegistrationRules.email)
    val age = schema.text(RegistrationField.AGE, RegistrationRules.ageText)
    val country = schema.text(RegistrationField.COUNTRY, RegistrationRules.country)
    val password = schema.text(RegistrationField.PASSWORD, RegistrationRules.password)
    val confirmPassword = schema.crossField(RegistrationField.CONFIRM_PASSWORD, dependsOn = setOf(RegistrationField.PASSWORD)) { form ->
        Rules.sameAs(form.text(RegistrationField.PASSWORD))
    }

    fun newProfile(values: ValidForm<RegistrationField>): NewProfile =
        NewProfile(username = values[username], email = values[email], age = values[age], password = values[password], country = values[country])
}
```

- A field filled from another screen (the country, picked on its own screen) is still a text field of the form: the screen's result arrives as its `FieldChanged`, so the rules, the parsed value and the submit treat it like a typed one (**kmp-navigation** [Screen results](../kmp-navigation/SKILL.md#screen-results)).

- **[Project]** `<Form>Field` and `<Form>Form` live together in `<Form>Form.kt`, next to the screen's Contract, never inside it: the Contract holds only UiState, events and effects, and a form shared by two screens (create and edit) needs its own file anyway.
- **[Project]** The form is a `@Factory` class when a field has an async check (the validator is injected), else an `object`. The ViewModel takes it as a constructor parameter, so a test builds it with fakes.
- **[Project]** `newProfile(values)` turns the parsed values into the use case's input in one place.

The screen's `UiState` holds one `FormState<K>`. It never pairs an input with its own error (`email: String` next to `emailError`): the field's text, error and flags are one `FieldState` (Konsist: `ScreenStateTest.uiStates_keepFieldErrorsInAFormState_neverNextToTheirInput`).

```kotlin
// core/presentation — form/FormState.kt (live code, abridged: KDoc)
data class FormState<K : Enum<K>>(
    val fields: Map<K, FieldState>,
    val submitAttempted: Boolean = false,
    val submitting: Boolean = false,
) : FormValues<K> {
    operator fun get(key: K): FieldState = checkNotNull(fields[key]) { "$key is not a field of this form" }
    val isValid: Boolean get() = fields.values.all { it.error == null }
    val canSubmit: Boolean get() = isValid && fields.values.none { it.isValidating } && !submitting
    val firstInvalidField: K? get() = fields.entries.firstOrNull { it.value.error != null }?.key
}
```

| Piece | What it does |
|---|---|
| `FieldState` | `text` / `checked`, `error: UiText?` (always computed), `showError`, `touched`, `dirty`, `async: AsyncCheck`; the screen reads `visibleError` |
| Reducers (pure) | `onChange(schema, key, text)`, `onCheckedChange`, `onBlur`, `onSubmitAttempt`, `withFieldErrors(map)`. A change re-validates that field **and the fields that depend on it**, nothing else |
| Derived | `isValid`, `canSubmit`, `firstInvalidField`, `validatedValues(schema)`: computed, never stored |
| `validatedValues(schema)` | `ValidForm<K>?`: null while anything is invalid or checking; `values[form.age]` is the parsed `Int` |
| `crossField(key, dependsOn) { form -> rule }` | a rule that reads other fields (`Rules.sameAs(form.text(PASSWORD))`); changing `PASSWORD` re-validates it |
| Messages | every `ValidationError` has one default message (`toUiText()`, `common_validation_*` in both languages); the schema's `messages` maps the form's own errors first; anything else shows `common_validation_invalid` |

- **[Project] One `FieldChanged(field, value)` event** for all text inputs, keyed by the `<Screen>Field` enum, plus `CheckedChanged(field, checked)` for checkboxes and `FieldBlurred(field)`. No per-field events.
- **[Project]** No `StateFlow` per field and no form base ViewModel: the reducers are MVI's own, called inside `updateState { }`, and testable without coroutines.
- **[Project]** The schema freezes on first use: declaring a field later, twice, or depending on an undeclared field throws.
- **[Project]** Text field values that should survive process death go to `SavedStateHandle`, which only Android restores (**kmp-presentation-mvi** [Process death](../kmp-presentation-mvi/SKILL.md#process-death)); a long form goes to a temporary store (**kmp-data-layer** [What survives](../kmp-data-layer/SKILL.md#what-survives-when-the-user-leaves)). Restore them with `schema.initialState(text = …)`. Passwords never do.

---

## When errors show

`ErrorDisplay` is the form's policy. Before the first submit, a field the user hasn't touched never shows an error; after it, every error is visible and live.

| Policy | A field's error shows once… | Use it when |
|---|---|---|
| `AfterSubmit` (default) | the user submits | submit is always enabled |
| `AfterBlur` | the user leaves the field, or submits | submit stays disabled until `canSubmit` (users must see why) |
| `Live` | the user types in it | short fields with instant feedback (a code) |

```kotlin
// feature/registration/presentation — create/CreateProfileViewModel.kt (live code, abridged: KDoc, the other events)
@KoinViewModel
internal class CreateProfileViewModel(
    private val registration: RegistrationForm,
    private val createProfile: CreateProfileUseCase,
    private val messages: UserMessageController,
) : MviViewModel<CreateProfileUiState, CreateProfileUiEvent, CreateProfileUiEffect>(
    CreateProfileUiState(form = registration.schema.initialState()),
) {
    private val schema = registration.schema

    override fun onEvent(event: CreateProfileUiEvent) = when (event) {
        is CreateProfileUiEvent.FieldChanged -> updateState { copy(form = form.onChange(schema, event.field, event.text)) }
        is CreateProfileUiEvent.FieldBlurred -> updateState { copy(form = form.onBlur(schema, event.field)) }
        CreateProfileUiEvent.Submit -> submit()
        // …
    }

    private fun submit() {
        when (val attempt = state.value.form.attemptSubmit(schema)) {
            is SubmitAttempt.Blocked -> {
                updateState { copy(form = attempt.state) }
                attempt.firstInvalidField?.let { sendEffect(CreateProfileUiEffect.Focus(it)) }
            }

            is SubmitAttempt.Ready -> {
                updateState { copy(form = attempt.state) }
                // … a photo that isn't sent yet stops here, with a message
                save(registration.newProfile(attempt.values).copy(photoId = photo?.id))
            }
        }
    }

    private fun save(profile: NewProfile) {
        launchSingle(Work.SAVE, busy = { copy(form = form.copy(submitting = it)) }) {
            createProfile(profile).fold(
                onSuccess = { saved -> updateState { copy(savedProfile = saved.toUiModel(), passwordVisible = false) } },
                onFailure = { error -> showFailure(error, profile) },
            )
        }
    }
}
```

- **[Project]** `attemptSubmit(schema)` is the whole submit flow: it shows every error and returns `Ready(values)` or `Blocked(firstInvalidField)`. The screen focuses that field on the `Focus` effect, which also scrolls it into view.
- **[Project]** `launchSingle` with `busy` is the submit guard: a double tap submits once, and `submitting` makes `canSubmit` false meanwhile.
- **[Project]** What reaches the use case is `validatedValues()`: the parsed, normalized values, never the raw text again.
- **[Project]** Loading while submitting is the blocking `LoadingOverlay` (**kmp-presentation-mvi** [Loading](../kmp-presentation-mvi/SKILL.md#loading)).

---

## Async checks

A check that needs I/O (is this username taken?) is an `AsyncValidator` from `core:common`, implemented in the feature's **domain** around a use case, and attached to the field: `schema.text(USERNAME, rules.username, async = usernameAvailable)`. The ViewModel starts the orchestration once:

```kotlin
// feature/registration/presentation — CreateProfileViewModel (live code)
init {
    schema.runAsyncChecks(viewModelScope, state, form = { it.form }) { change -> updateState { copy(form = change(form)) } }
}
```

The validator wraps a use case and turns a failed lookup into `Unavailable`:

```kotlin
// feature/registration/domain — validation/UsernameAvailability.kt (live code, abridged: KDoc)
@Factory
class UsernameAvailability(private val checkAvailability: CheckUsernameAvailabilityUseCase) : AsyncValidator<String, RegistrationError> {
    override suspend fun validate(input: String): AsyncValidation<RegistrationError> = checkAvailability(input).fold(
        onSuccess = { available -> if (available) AsyncValidation.Valid else AsyncValidation.Invalid(RegistrationError.UsernameTaken) },
        onFailure = { error -> AsyncValidation.Unavailable(error) },
    )
}
```

- **[Project]** The check runs on the **parsed** value, and only after the field's sync rules pass: a 3-character username is never sent.
- **[Project]** It waits `ASYNC_CHECK_DEBOUNCE` (400 ms) after the last keystroke, and a new value cancels the running check, so only the latest value's result lands.
- **[Project]** Meanwhile the field is `AsyncCheck.Checking` (`isValidating`): the screen shows progress and `canSubmit` is false.
- **[Project]** `AsyncValidation.Unavailable` (offline, server down) becomes `AsyncCheck.Unavailable(message)`: a hint, never an error. The server decides on submit.
- **[Project]** Test it on virtual time with `runTest`, `advanceTimeBy` and `core:testing`'s `FakeAsyncValidator` (`calls`, `result`, and `hold` to keep a check running).

---

## Messages

Generic rules need no strings of their own: `Rules.length(min = 8)` fails with `TooShort(8)`, which already reads "Use at least 8 characters" in every language. A form only writes text for its **own** errors:

```kotlin
// feature/registration/presentation — mapper/RegistrationMappers.kt (live code, abridged: imports)
internal fun registrationMessage(error: Error): UiText? = when (error) {
    ProfileRuleError.UsernameCharacters -> UiText.Resource(Res.string.registration_validation_username_characters)
    ProfileRuleError.PasswordNeedsDigit -> UiText.Resource(Res.string.registration_validation_password_digit)
    RegistrationError.UsernameTaken -> UiText.Resource(Res.string.registration_validation_username_taken)
    ValidationError.MustMatch -> UiText.Resource(Res.string.registration_validation_password_mismatch)
    else -> null
}
```

A generic error can get a clearer text for one form (`MustMatch` → "Passwords don't match"); `null` falls back to the shared message.

```kotlin
// feature/registration/presentation — create/CreateProfileScreen.kt (live code, abridged: the other fields)
FormInputField(
    field = form[RegistrationField.USERNAME],
    onValueChange = changed(RegistrationField.USERNAME),
    onBlur = blurred(RegistrationField.USERNAME),
    label = stringResource(Res.string.registration_create_username),
    leadingIcon = AppIcons.Person,
    focusRequester = focus.requester(RegistrationField.USERNAME),
    modifier = Modifier.fillMaxWidth(),
)
FormPasswordField(
    field = state.form[RegistrationField.CONFIRM_PASSWORD],
    onValueChange = changed(RegistrationField.CONFIRM_PASSWORD),
    onBlur = blurred(RegistrationField.CONFIRM_PASSWORD),
    visible = state.passwordVisible,
    onVisibilityChange = { onEvent(CreateProfileUiEvent.PasswordVisibilityChanged(it)) },
    label = stringResource(Res.string.registration_create_confirm_password),
    imeAction = ImeAction.Done,
    onImeAction = onSubmit,
    focusRequester = focus.requester(RegistrationField.CONFIRM_PASSWORD),
    modifier = Modifier.fillMaxWidth(),
)
PillButton(
    text = stringResource(Res.string.registration_create_submit),
    onClick = submit,
    enabled = form.canSubmit,
    modifier = Modifier.fillMaxWidth(),
)
```

The Entry holds `rememberFormFocus<RegistrationField>()` and calls `focus.focus(effect.field)` on the `Focus` effect.

| Adapter | Binds to |
|---|---|
| `FormInputField`, `FormPasswordField`, `FormPhoneField`, `FormCodeInput` | the design-system input of the same name, text = `field.text` |
| `FormCurrencyField` | `CurrencyField`; the field's text is the amount in minor units (`"12550"`), so a number rule parses it |
| `FormCheckbox` | `LabeledCheckbox`, with the visible error under it |

- **[Project]** Each adapter shows `visibleError`, else the async state (`Checking…`, or the unavailable hint), else the screen's `helper`; reports leaving the field as `onBlur` (which marks it touched); announces the error to screen readers (`semantics { error(…) }`); and sets the keyboard action: **Next** by default, which moves to the next field. Give the last field `ImeAction.Done` and `onImeAction = submit`.
- **[Project]** The design-system inputs stay free of form types: they only gained the generic `imeAction` / `onImeAction` parameters.
- **[Compose]** `rememberFormFocus<K>()` holds one `FocusRequester` per field; the screen calls `focus.focus(field)` on the ViewModel's `Focus` effect, and the focused field scrolls itself into view. Use a `Column` with `verticalScroll`, not a lazy list: a field that isn't composed can't take focus.

- **[Project]** A new generic message goes in `core:presentation`'s `ValidationMessages.kt` with a `common_validation_<rule>` string in every language; a form's own message is `<feature>_validation_<field>_<rule>` (**kmp-compose-components** [String Resources](../kmp-compose-components/SKILL.md#string-resources)).
- **[Project]** Limits are arguments (`%1$s`, plurals for counts), never written into the text. Pass a date as the `LocalDate` and a number as `LocalizedNumber(value)`, never as text: `UiText` writes them in the user's locale when it is shown ("before 3 Des 2026", "1.500.000 atau kurang").
- **[Compose]** The Screen never decides *whether* a field is invalid: that is already in the state, and the adapters show it.

---

## Backend field errors

A backend can reject input the client accepted (a username taken by now, a password found in a breach). It answers with the error envelope, and `safeApiCall` turns it into `DataError.Api(code, message, fieldErrors, correlationId)`: one `FieldError(field, message)` per `details[]` entry that names an input (**kmp-error-handling**, **kmp-network**). The backend's text for a field is written for users, so **the screen shows it as it is**; the app never writes its own text for a server field error. Handle it in two steps (live: the registration sample, whose stand-in backend, `ProfileServiceLocalDataSource`, refuses a username taken by now, one with `admin` in it, and a disposable email domain).

1. **[Project] The repository** promotes the codes the feature knows to a domain error that carries the field errors, with the API's field names as strings (the domain doesn't know the screen's enum). Codes are constants, never literals:

   ```kotlin
   // feature/registration/domain — model/RegistrationError.kt (live code, abridged: the other cases)
       data class Rejected(val fieldErrors: List<DataError.Api.FieldError>) : RegistrationError

   // feature/registration/data — repository/ProfileRepositoryImpl.kt (live code)
       private fun toRegistrationError(error: DataError): RegistrationError =
           if (error is DataError.Api && error.code == RegistrationApiCodes.VALIDATION_ERROR && error.fieldErrors.isNotEmpty()) {
               RegistrationError.Rejected(error.fieldErrors)
           } else {
               RegistrationError.Data(error)
           }
   ```

2. **[Project] The ViewModel** puts them on the form with `withServerFieldErrors(errors, fieldOf)`. `fieldOf` maps the API's names to the screen's enum (`<Feature>ApiFields`, in the presentation module) and returns null for a name the form doesn't have. The result has the new form, `firstField` (the first marked field in form order: focus it) and `unmatchedMessage` (the errors that name no field here, as one message):

   ```kotlin
   // feature/registration/presentation — create/CreateProfileViewModel.kt (live code)
       private fun showServerErrors(error: RegistrationError.Rejected) {
           val result = state.value.form.withServerFieldErrors(error.fieldErrors, RegistrationApiFields::toField)
           updateState { copy(form = result.state) }
           result.firstField?.let { sendEffect(CreateProfileUiEffect.Focus(it)) }
           result.unmatchedMessage?.let { messages.post(it) }
       }
   ```

- **[Project]** Several errors on one field are joined with a newline. A field error without text gets the generic `common_validation_invalid`; unmatched errors without text get `error_unknown`.
- **[Project]** A server error shows at once and gives way to the rules as soon as the user changes that field.
- **[Project]** A domain error that already names its input (live: `RegistrationError.InvalidInput(input, error)` from the use case's own check) has no server text: it goes on its field with `withFieldErrors(mapOf(field to schema.messageFor(error)))` plus a `Focus` effect, as `CreateProfileViewModel.showOnField` does.
- **[Project]** Any other failure is a message from the feature's mapper (its `Data` case delegates to `core:presentation`'s `DataError.toMessage()`), **kmp-presentation-mvi** [UI models and messages](../kmp-presentation-mvi/SKILL.md#ui-models-and-messages).
- **[Project]** `UiText.Dynamic(message)` is allowed **only** here: a backend validation message is written for users. Raw exception text never is.

## Unsaved changes

Leaving an edited form asks first: "Discard changes?", with **Discard** and **Keep editing** (a destructive `ConfirmDialog`). `FormState.edited` is true once the user changed any field (`dirty`); leaving a field without typing, or values the form started with, don't count.

- **One Back event.** The top bar's back button sends `Back`; `UnsavedChangesGuard` (`core:presentation`) sends the same `Back` for system back and the iOS swipe while the form is edited, through `NavigationBackHandler` (`navigationevent`, the back API Navigation 3 itself uses). A form that isn't edited doesn't catch system back at all.
- **The ViewModel decides**, so the rule is tested without a UI: `Back` on an edited form sets `confirmingDiscard` in the UiState; otherwise it navigates. `DiscardChanges` clears the flag and navigates; `KeepEditing` clears it.
- **Saving isn't leaving.** A successful submit navigates with its own effect, never through `Back`, so it doesn't ask. A screen that stays after saving (registration's confirmation) says when its changes count: `hasUnsavedChanges = savedProfile == null && form.edited`.

```kotlin
// CreateProfileScreen.kt (live code)
UnsavedChangesGuard(
    edited = state.hasUnsavedChanges,
    asking = state.confirmingDiscard,
    onBack = { onEvent(CreateProfileUiEvent.Back) },
    onDiscard = { onEvent(CreateProfileUiEvent.DiscardChanges) },
    onKeepEditing = { onEvent(CreateProfileUiEvent.KeepEditing) },
)
```

`scripts/new-screen.sh <feature> <screen> --with-form` (and `new-feature.sh --with-form`) generates the flag, the three events, the guard and their tests. Tests find the buttons with `getString(UnsavedChangesGuardDefaults.discardText)` / `keepEditingText`.

---

## Coming from another style

| Elsewhere | Here |
| --- | --- |
| `ValidationResult(isValid, errorMessage: String)` | `Validator<I, O, E>` returning `Result`, text added in presentation ([Rules](#rules-domain)) |
| A rule registry, `Map<String, List<Validator<Any>>>`, annotations | A typed `FormSchema<K>` keyed by the screen's enum ([Form state](#form-state-corepresentation-form)) |
| Validating in the composable, `derivedStateOf { isValid }` | `FormState`'s derived `isValid` / `canSubmit` |
| `onUsernameChange`, `onPasswordChange` events / actions | One `FieldChanged(field, value)` with a `<Screen>Field` enum |
| A `StateFlow` per field, a `FormViewModel` base | Pure reducers on one `FormState` inside the screen's `UiState` |
| Submitting the raw text and parsing again | `validatedValues()`: the parsed values |
| `value.length < min` | `Rules.length(min)`: visible characters of the trimmed value |
| One "required" string per form | `ValidationError.Required` and its one default message |
| Showing `e.message` | `UiText.Dynamic` only for backend validation text ([Backend field errors](#backend-field-errors)) |
| `"VALIDATION_ERROR"` / `"username"` literals in code | `<Feature>ApiCodes` / `<Feature>ApiFields` constants |

---

## Naming

| Thing | Pattern | Example (live unless marked) |
| --- | --- | --- |
| A form's rules | `<Form>Rules` object (domain) | `RegistrationRules.username` |
| A form's own rule errors | `<Name>RuleError` sealed interface (domain) | `ProfileRuleError.UsernameCharacters` |
| The feature's errors | `<Feature>Error` sealed interface (domain) | `RegistrationError.UsernameTaken` |
| Limit | `<FIELD>_<RULE>` constant on the rules object | `USERNAME_MIN_LENGTH` |
| Schema | `<Form>Form` class with `schema` and `Field` handles (presentation) | `RegistrationForm` |
| Field enum / events | `<Form>Field` / `FieldChanged`, `CheckedChanged`, `FieldBlurred` | `RegistrationField.USERNAME` |
| Message | `common_validation_<rule>` (shared), `<feature>_validation_<field>_<rule>` (a form's own) | `registration_validation_username_taken` |
| Backend constants | `<Feature>ApiCodes` (data), `<Feature>ApiFields` (presentation) | `RegistrationApiCodes.VALIDATION_ERROR`, `RegistrationApiFields.USERNAME` |

---

## Checklist: a new form

- [ ] A `<Form>Rules` object in the feature's domain, built from `Rules` and `Normalize`; limits as constants ([Rules](#rules-domain)).
- [ ] The submitting use case validates again with the same rule values.
- [ ] A `<Form>Form` with a `FormSchema<<Screen>Field>` and its `Field` handles; the `UiState` holds one `FormState` ([Form state](#form-state-corepresentation-form)).
- [ ] An `ErrorDisplay` that fits the submit button: `AfterBlur` when submit stays disabled until valid ([When errors show](#when-errors-show)).
- [ ] Submit: `attemptSubmit(schema)`, then `launchSingle(busy = …)` with the `Ready` values, or a `Focus` effect for `Blocked.firstInvalidField`.
- [ ] Async checks: an `AsyncValidator` in the domain, `runAsyncChecks` once in `init` ([Async checks](#async-checks)).
- [ ] Only the form's own errors get strings, as `<feature>_validation_<field>_<rule>` ([Messages](#messages)).
- [ ] Backend `VALIDATION_ERROR`-style codes land on the right fields, with the API's own text, through `withServerFieldErrors` ([Backend field errors](#backend-field-errors)).
- [ ] Back on an edited form asks first: `confirmingDiscard`, `DiscardChanges` / `KeepEditing` and `UnsavedChangesGuard` ([Unsaved changes](#unsaved-changes)).
- [ ] Start from the registration sample (`feature/registration`): it has each piece above.
- [ ] Tests: the rules table-style with `core:testing`'s helpers and `AdversarialInputs` (**kmp-unit-testing**), the reducers and ViewModel submit flow (**kmp-unit-testing**), error rendering (**kmp-ui-testing**).
