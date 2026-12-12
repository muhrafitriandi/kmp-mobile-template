---
name: kmp-form-validation
description: |
  Forms and input validation for this KMP (Android + iOS) project - typed rules in the domain (Validator, Rules, Normalize and ValidationError in core:common, combined with then/and/all, a form's rule values in its domain), the use case validating again, FormField<T> in core:presentation, validate on first submit then live, one FieldChanged(field, value) event, field errors as UiText, errors in InputField / PasswordField (supportingText, isError), backend field errors (DataError.Api) on the right input, and validation string names. Use it when building a form, a login/register/profile screen, a validator or a field error, or showing server validation errors. Trigger on "form", "validation", "validator", "validate input", "field error", "FormField", "TextFieldState", "ValidationResult", "isValid", "Validator<T>", "required field", "min length", "submit button", "FieldChanged", "isError", "supportingText", "server validation error", or "VALIDATION_ERROR".
---

# KMP Forms & Validation

Validation **rules** are domain logic, so they return typed errors: generic rules in `core:common`, a form's validator in `feature:<name>:domain`. Turning those errors into text and showing them is presentation: `FormField` in `core:presentation`, the screen's state, ViewModel and messages in `feature:<name>:presentation`. Everything is `commonMain` and runs on Android and iOS. This skill connects the two halves. Decision: [ADR 0004](../../../docs/adr/0004-network-config-and-storage-patterns.md).

> For which layer owns what, see **kmp-clean-architecture**; for `Result`, `Error`, `DataError.Api` and feature errors, **kmp-error-handling**; for the Contract, `MviViewModel`, `UiText` and process death, **kmp-presentation-mvi**; for the `InputField` / `PasswordField` components and the string naming rule, **kmp-compose-components**; for testing validators and ViewModels, **kmp-unit-testing**; for testing error rendering, **kmp-ui-testing**.

Rules in this skill carry a level, so you know which ones are negotiable:

| Tag | Meaning |
|---|---|
| **[Kotlin]** | General Kotlin / form-UX practice: true in any codebase |
| **[Compose]** | How the screen shows the state |
| **[Project]** | A mandatory rule of this project, enforced by `RulesTest` (the rules), Konsist `LayerTest` in `:architecture-test` (no Compose or resources in the domain), otherwise checked in review |

How to read its examples:
- **`(live code)`** marks `core:common`'s `validation/` and `core:presentation`'s `form/FormField.kt`, which every project keeps.
- This project has **no form yet**, so every `auth` / `Login*` / `SignIn*` name (`LoginValidator`, `LoginUiState`, `LoginViewModel`, `SignInError`, `AuthApiCodes`, `auth_validation_*` strings) is **illustrative**: the shape every form follows.

---

## Principles

- **[Project] Rules are domain and return typed errors, never text.** No `UiText`, `StringResource` or Compose in a validator ([Rules](#rules-domain)).
- **[Kotlin] The first failing rule wins.** A field's rules chain with `flatMap` and report one error at a time.
- **[Kotlin] Errors appear after the first submit, then live** ([Validate on first submit, then live](#validate-on-first-submit-then-live)).
- **[Project] The use case validates again.** The ViewModel's validation is for user experience; the use case's is the guarantee.
- **[Compose] Composables never decide validity.** The state already carries each field's error ([Messages](#messages-presentationmapper)).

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
// Illustrative — feature/auth/domain, validation/LoginRules.kt
object LoginRules {
    const val USERNAME_MIN_LENGTH = 6
    const val PASSWORD_MIN_LENGTH = 8

    val username = Normalize.trim() then Rules.required() then Rules.length(min = USERNAME_MIN_LENGTH)
    val password = Rules.required() then Rules.length(min = PASSWORD_MIN_LENGTH)
    val age = Normalize.trim() then Rules.required() then Rules.int() then Rules.atLeast(18) // String in, Int out
}
```

- **[Kotlin]** Lengths are **code points of the trimmed value**: surrounding spaces never satisfy a minimum, and an emoji counts as one character. A grapheme built from several code points (a flag, a ZWJ family emoji) still counts as several; a form that cares needs a grapheme breaker first.
- **[Kotlin]** `required()` also rejects invisible-only text (zero-width spaces, direction marks), which `isBlank()` lets through. Parsers (`int()`, `decimal()`, `date()`) read the trimmed text and never wrap around: an `Int` overflow is `TooLarge(Int.MAX_VALUE)`.
- **[Project]** Each rule is an extension on the `Rules` object, one file per kind (`Rules.kt`, `TextRules.kt`, `NumberRules.kt`, `DateRules.kt`): call it as `Rules.int()` and import it (`core.common.validation.int`).
- **[Project]** Text rules return the input unchanged: put `Normalize.trim()` first when the trimmed value is what gets submitted.
- **[Project]** The use case that submits the form **validates again** with the same rule values before calling the repository.
- **[Project]** Rules never return text: no `UiText`, no `StringResource`, no Compose in the domain (Konsist `LayerTest`).
- **[Kotlin]** No rule registries or `Map<FieldKey, List<Validator<Any>>>`: every rule is typed and needs no casts.
- **[Project]** A new generic rule is one function in `Rules`, one `ValidationError` case and one default message, with rows in `RulesTest`. A rule only one form needs is `Rules.rule(error) { … }` with the form's own error, in that form's domain.
- **[Project]** Test a rule table-style with `core:testing`'s `shouldAccept` / `shouldReject` / `assertValid` / `assertInvalid`, and run the `AdversarialInputs` groups that apply to the field.

---

## Field state (`core:presentation`)

```kotlin
// core/presentation — form/FormField.kt (live code, abridged: imports)
/** One form input in a screen's UiState (kmp-form-validation). */
@Immutable
data class FormField<T>(
    val value: T,
    val error: UiText? = null,
) {
    val isValid: Boolean get() = error == null
}
```

The screen's `UiState` holds one `FormField` per input, plus a flag that says whether errors should be shown yet:

```kotlin
// Illustrative — feature/auth/presentation, login/LoginContract.kt
data class LoginUiState(
    val username: FormField<String> = FormField(""),
    val password: FormField<String> = FormField(""),
    val showErrors: Boolean = false,          // false until the first submit
    val isSubmitting: Boolean = false,
) {
    val canSubmit: Boolean get() = !isSubmitting
}

enum class LoginField { USERNAME, PASSWORD }

sealed interface LoginUiEvent {
    data class FieldChanged(val field: LoginField, val value: String) : LoginUiEvent
    data object Submit : LoginUiEvent
}
```

- **[Project] One `FieldChanged(field, value)` event** for all text inputs, keyed by a per-screen `<Screen>Field` enum. Checkbox or switch inputs get their own typed event (`TermsToggled(checked)`), because their value isn't a `String`.
- **[Project]** Text field values that must survive process death go to `SavedStateHandle` (**kmp-presentation-mvi** [Process death](../kmp-presentation-mvi/SKILL.md#process-death)). Passwords never do.

---

## Validate on first submit, then live

**[Kotlin]** Users shouldn't see "required" before they've typed anything. Errors appear after the first submit, and from then on they update on every keystroke:

```kotlin
// Illustrative — feature/auth/presentation, login/LoginViewModel.kt
@KoinViewModel
class LoginViewModel(
    private val validator: LoginValidator,
    private val signIn: SignInUseCase,
) : MviViewModel<LoginUiState, LoginUiEvent, LoginUiEffect>(LoginUiState()) {

    override fun onEvent(event: LoginUiEvent) = when (event) {
        is LoginUiEvent.FieldChanged -> onFieldChanged(event.field, event.value)
        LoginUiEvent.Submit -> submit()
    }

    private fun onFieldChanged(field: LoginField, value: String) = updateState {
        when (field) {
            LoginField.USERNAME -> copy(username = FormField(value, usernameError(value).takeIf { showErrors }))
            LoginField.PASSWORD -> copy(password = FormField(value, passwordError(value).takeIf { showErrors }))
        }
    }

    private fun submit() {
        if (!state.value.canSubmit) return
        updateState {
            val checked = copy(
                showErrors = true,
                username = username.copy(error = usernameError(username.value)),
                password = password.copy(error = passwordError(password.value)),
            )
            // Set in the same update as the check, so a second tap is refused before the request starts.
            checked.copy(isSubmitting = checked.username.isValid && checked.password.isValid)
        }
        val form = state.value
        if (!form.isSubmitting) return

        viewModelScope.launch {
            signIn(SignInParams(form.username.value, form.password.value))
                .onSuccess { sendEffect(LoginUiEffect.OpenHome) }
                .onFailure { error -> applyError(error) }
            updateState { copy(isSubmitting = false) }
        }
    }

    private fun usernameError(value: String): UiText? =
        validator.validateUsername(value).fold(onSuccess = { null }, onFailure = { it.toUiText() })

    private fun passwordError(value: String): UiText? =
        validator.validatePassword(value).fold(onSuccess = { null }, onFailure = { it.toUiText() })
}
```

- **[Project]** Before the first submit, `onFieldChanged` stores the value with no error; after it, every change re-validates that field.
- **[Kotlin]** `isSubmitting` is set in the same synchronous update that validates, so a double tap can't start two requests (`canSubmit` refuses the second).
- **[Project]** Loading while submitting is the blocking `LoadingOverlay` (**kmp-presentation-mvi** [Loading](../kmp-presentation-mvi/SKILL.md#loading)).

---

## Messages (`presentation/mapper/`)

```kotlin
// Illustrative — feature/auth/presentation, mapper/
internal fun UsernameError.toUiText(): UiText = when (this) {
    UsernameError.REQUIRED -> UiText.Resource(Res.string.auth_validation_username_required)
    UsernameError.TOO_SHORT -> UiText.Resource(Res.string.auth_validation_username_too_short, LoginValidator.USERNAME_MIN_LENGTH)
}
```

```xml
<!-- Illustrative — feature/auth/presentation/src/commonMain/composeResources/values/strings.xml -->
<!-- Validation: <feature>_validation_<field>_<rule> -->
<string name="auth_validation_username_required">Username is required</string>
<string name="auth_validation_username_too_short">Username must be at least %1$d characters</string>
```

```kotlin
// Illustrative — in LoginScreen
InputField(
    value = state.username.value,
    onValueChange = { onEvent(LoginUiEvent.FieldChanged(LoginField.USERNAME, it)) },
    label = stringResource(Res.string.auth_login_username_label),
    supportingText = state.username.error?.asString(),
    isError = state.username.error != null,
)
```

- **[Project]** One `toUiText()` per error enum, `internal`, in the feature's `presentation/mapper/`. Every case maps to a `<feature>_validation_<field>_<rule>` string (**kmp-compose-components** [String Resources](../kmp-compose-components/SKILL.md#string-resources)).
- **[Project]** Limits are passed as positional arguments (`%1$d`), never written into the text.
- **[Compose]** The Screen shows `field.error?.asString()` in `supportingText` and sets `isError = field.error != null` on the design system's `InputField` / `PasswordField`. Composables never decide *whether* a field is invalid: that is already in the state.

---

## Backend field errors

A backend can reject input the client accepted (username taken, password policy). It answers with the error envelope, which becomes `DataError.Api(code, message, field)` (**kmp-error-handling**). Handle it in two steps.

1. **[Project] The repository** promotes the codes the feature knows to a domain error that names the field as a string (the domain doesn't know the screen's enum). Codes are constants, never literals:

   ```kotlin
   // Illustrative — feature/auth/domain
   sealed interface SignInError : Error {
       data object InvalidCredentials : SignInError
       data class InvalidInput(val field: String?, val message: String?) : SignInError
       data class Data(val error: DataError) : SignInError
   }

   // Illustrative — feature/auth/data, repository/AuthRepositoryImpl.kt
   private fun toSignInError(error: DataError): SignInError =
       if (error is DataError.Api && error.code == AuthApiCodes.VALIDATION_ERROR) SignInError.InvalidInput(error.field, error.message)
       else SignInError.Data(error)

   internal object AuthApiCodes { const val VALIDATION_ERROR = "VALIDATION_ERROR" }
   ```

2. **[Project] The ViewModel** puts it on the matching field and shows everything else as a message:

   ```kotlin
   // Illustrative — LoginViewModel; field names are the backend's `details[].type`, as constants in the presentation module
   private fun applyError(error: SignInError) {
       if (error !is SignInError.InvalidInput) return messages.post(UserMessage(error.toMessage()))
       val text = error.message?.let(UiText::Dynamic) ?: UiText.Resource(Res.string.auth_validation_invalid)
       when (error.field) {
           AuthApiFields.USERNAME -> updateState { copy(username = username.copy(error = text)) }
           AuthApiFields.PASSWORD -> updateState { copy(password = password.copy(error = text)) }
           else -> messages.post(UserMessage(text))   // reducers stay pure: messages go outside updateState
       }
   }

   internal object AuthApiFields {
       const val USERNAME = "username"
       const val PASSWORD = "password"
   }
   ```

- **[Project]** `SignInError.toMessage()` is the feature's own mapper (its `Data` case delegates to `core:presentation`'s `DataError.toMessage()`), **kmp-presentation-mvi** [UI models and messages](../kmp-presentation-mvi/SKILL.md#ui-models-and-messages).
- **[Project]** `UiText.Dynamic(message)` is allowed **only** here: a backend validation message is written for users. Raw exception text never is.

---

## Coming from another style

| Elsewhere | Here |
| --- | --- |
| `ValidationResult(isValid, errorMessage: String)` | `EmptyResult<<Field>Error>`, text added in presentation ([Rules](#rules-domain)) |
| A rule registry, `Map<Field, List<Validator<Any>>>`, `Validator<T>` interfaces | One typed function per field on a `<Form>Validator` |
| Validating in the composable, `derivedStateOf { isValid }` | The state carries each field's error ([Field state](#field-state-corepresentation)) |
| `onUsernameChange`, `onPasswordChange` events / actions | One `FieldChanged(field, value)` with a `<Screen>Field` enum |
| Error strings in the domain or the ViewModel | `toUiText()` in `presentation/mapper/` ([Messages](#messages-presentationmapper)) |
| Errors shown from the first keystroke | After the first submit, then live ([Validate on first submit, then live](#validate-on-first-submit-then-live)) |
| `value.length < min` | `requireMinLength`: code points of the trimmed value |
| Showing `e.message` | `UiText.Dynamic` only for backend validation text ([Backend field errors](#backend-field-errors)) |
| `"VALIDATION_ERROR"` / `"username"` literals in code | `<Feature>ApiCodes` / `<Feature>ApiFields` constants |

---

## Naming

| Thing | Pattern | Example (illustrative) |
| --- | --- | --- |
| Field error | `<Field>Error` enum | `UsernameError` |
| Validator | `<Form>Validator` (domain, `@Factory`) | `LoginValidator` |
| Limit | `<FIELD>_<RULE>` constant on the validator | `USERNAME_MIN_LENGTH` |
| Field enum / event | `<Screen>Field` / `FieldChanged(field, value)` | `LoginField.USERNAME` |
| Message | `<feature>_validation_<field>_<rule>` | `auth_validation_username_too_short` |
| Backend constants | `<Feature>ApiCodes` (data), `<Feature>ApiFields` (presentation) | `AuthApiCodes.VALIDATION_ERROR` |

---

## Checklist: a new form

- [ ] Per-field error enums and a `<Form>Validator` in the feature's domain, built from the `core:common` rules; limits as constants ([Rules](#rules-domain)).
- [ ] The submitting use case validates again.
- [ ] `UiState` has a `FormField` per input, `showErrors` and `isSubmitting`. The screen has a `<Screen>Field` enum and one `FieldChanged` event ([Field state](#field-state-corepresentation)).
- [ ] Errors appear after the first submit, then live; `isSubmitting` is set in the same update as the check ([Validate on first submit, then live](#validate-on-first-submit-then-live)).
- [ ] Every error has a `toUiText()` with a `<feature>_validation_<field>_<rule>` string. Limits are passed as arguments, not hard-coded in text ([Messages](#messages-presentationmapper)).
- [ ] Backend `VALIDATION_ERROR`-style codes land on the right field, through code and field constants ([Backend field errors](#backend-field-errors)).
- [ ] Tests: validator rules (**kmp-unit-testing**, including unicode, emoji and whitespace-only input), ViewModel submit/live behaviour (**kmp-unit-testing**), error rendering (**kmp-ui-testing**).
