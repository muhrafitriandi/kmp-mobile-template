---
name: kmp-form-validation
description: |
  Forms and input validation for this Kotlin Multiplatform (Android + iOS) template - typed validation rules in the domain (requireNotBlank / requireMinLength / requireMatches / requireChecked in core:common, chained with flatMap, per-field error enums, <Form>Validator classes), the use case validating again, FormField<T> state in core:presentation, validate-on-first-submit-then-live behaviour, the single FieldChanged(field, value) event, mapping field errors to UiText with arguments, showing errors in InputField / PasswordField (supportingText, isError), showing backend field errors (DataError.Api) on the right input, and the string-resource naming rule for validation messages. Use this skill whenever building a form, a login/register/profile screen, a validator, a field error, or wiring server-side validation errors into the UI. Trigger on phrases like "form", "validation", "validator", "validate input", "field error", "FormField", "FieldState", "TextFieldState", "ValidationResult", "isValid", "errorMessage", "Validator<T>", "rule registry", "required field", "min length", "terms checkbox", "submit button", "FieldChanged", "onValueChange", "derivedStateOf", "isError", "supportingText", "server validation error", or "VALIDATION_ERROR".
---

# KMP Forms & Validation

Validation **rules** are domain logic, so they return typed errors: generic rules in `core:common`, a form's validator in `feature:<name>:domain`. Turning those errors into text and showing them is presentation: `FormField` in `core:presentation`, the screen's state, ViewModel and messages in `feature:<name>:presentation`. Everything is `commonMain` and runs on Android and iOS. This skill connects the two halves. Decision: [ADR 0004](../../../docs/adr/0004-patterns-adopted-from-advanced-multi-modular-architecture.md).

> For which layer owns what, see **kmp-clean-architecture**; for `Result`, `Error`, `DataError.Api` and feature errors, **kmp-error-handling**; for the Contract, `MviViewModel`, `UiText` and process death, **kmp-presentation-mvi**; for the `InputField` / `PasswordField` components and the string naming rule, **kmp-compose-components**; for testing validators and ViewModels, **kmp-unit-testing**; for testing error rendering, **kmp-ui-testing**.

Rules in this skill carry a level, so you know which ones are negotiable:

| Tag | Meaning |
|---|---|
| **[Kotlin]** | General Kotlin / form-UX practice: true in any codebase |
| **[Compose]** | How the screen shows the state |
| **[Project]** | A mandatory rule of this template, enforced by `RulesTest` (the rules), Konsist `LayerTest` in `:architecture-test` (no Compose or resources in the domain), otherwise checked in review |

This skill applies to the template and to every project created from it (`docs/NEW_PROJECT.md`). How to read its examples:
- **`(live code)`** marks `core:common`'s `validation/Rules.kt` and `core:presentation`'s `form/FormField.kt`, which every project keeps.
- The template has **no form yet**, so every `auth` / `Login*` / `SignIn*` name (`LoginValidator`, `LoginUiState`, `LoginViewModel`, `SignInError`, `AuthApiCodes`, `auth_validation_*` strings) is **illustrative**: the shape every form follows.

---

## Principles

- **[Project] Rules are domain and return typed errors, never text.** No `UiText`, `StringResource` or Compose in a validator ([Rules](#rules-domain)).
- **[Kotlin] The first failing rule wins.** A field's rules chain with `flatMap` and report one error at a time.
- **[Kotlin] Errors appear after the first submit, then live** ([Validate on first submit, then live](#validate-on-first-submit-then-live)).
- **[Project] The use case validates again.** The ViewModel's validation is for user experience; the use case's is the guarantee.
- **[Compose] Composables never decide validity.** The state already carries each field's error ([Messages](#messages-presentationmapper)).

---

## Rules (domain)

Generic building blocks live in `core:common`. They are pure functions that return `EmptyResult<E>`, so a field's rules chain with `flatMap`:

```kotlin
// core/common — validation/Rules.kt (live code, abridged: imports)
// Generic rules; a form chains them with flatMap, so the first failing rule wins (kmp-form-validation).

fun <E : Error> requireNotBlank(value: String, error: E): EmptyResult<E> = if (value.isBlank()) Result.Failure(error) else Result.Success(Unit)

/**
 * Counts code points of the trimmed value: surrounding spaces never satisfy a minimum, and an emoji counts as one, not two UTF-16 chars.
 * shortcut: a multi-code-point grapheme (flag, ZWJ family emoji) still counts as several; needs a grapheme breaker if a form ever cares.
 */
fun <E : Error> requireMinLength(
    value: String,
    min: Int,
    error: E,
): EmptyResult<E> = if (value.trim().codePointCount() < min) Result.Failure(error) else Result.Success(Unit)

fun <E : Error> requireMatches(
    value: String,
    regex: Regex,
    error: E,
): EmptyResult<E> = if (regex.matches(value.trim())) Result.Success(Unit) else Result.Failure(error)

fun <E : Error> requireChecked(value: Boolean, error: E): EmptyResult<E> = if (value) Result.Success(Unit) else Result.Failure(error)

private fun String.codePointCount(): Int = indices.count { i -> !(this[i].isLowSurrogate() && i > 0 && this[i - 1].isHighSurrogate()) }
```

Each field gets its own error enum, and each form gets one validator in the feature's domain:

```kotlin
// Illustrative — feature/auth/domain, validation/
enum class UsernameError : Error { REQUIRED, TOO_SHORT }
enum class PasswordError : Error { REQUIRED, TOO_SHORT }

@Factory
class LoginValidator {
    fun validateUsername(value: String): EmptyResult<UsernameError> =
        requireNotBlank(value, UsernameError.REQUIRED)
            .flatMap { requireMinLength(value, USERNAME_MIN_LENGTH, UsernameError.TOO_SHORT) }

    fun validatePassword(value: String): EmptyResult<PasswordError> =
        requireNotBlank(value, PasswordError.REQUIRED)
            .flatMap { requireMinLength(value, PASSWORD_MIN_LENGTH, PasswordError.TOO_SHORT) }

    companion object {
        const val USERNAME_MIN_LENGTH = 6
        const val PASSWORD_MIN_LENGTH = 8
    }
}
```

- **[Kotlin]** Lengths are **code points of the trimmed value**: surrounding spaces never satisfy a minimum, and an emoji counts as one character. A grapheme built from several code points (a flag, a ZWJ family emoji) still counts as several; a form that cares needs a grapheme breaker first.
- **[Project]** Limits (`USERNAME_MIN_LENGTH`) are constants on the validator, so presentation passes the same number into the message.
- **[Project]** The use case that submits the form (`SignInUseCase`) **validates again** before calling the repository.
- **[Project]** Rules never return text: no `UiText`, no `StringResource`, no Compose in the domain (Konsist `LayerTest`).
- **[Kotlin]** No rule registries or `Map<FieldKey, List<Validator<Any>>>`. A validator function per field is typed, needs no casts, and is easy to test.
- **[Project]** A new generic rule goes into `Rules.kt` with a case in `RulesTest`; a rule only one form needs stays in that form's validator.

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
       if (error !is SignInError.InvalidInput) return sendEffect(LoginUiEffect.ShowMessage(error.toMessage()))
       val text = error.message?.let(UiText::Dynamic) ?: UiText.Resource(Res.string.auth_validation_invalid)
       when (error.field) {
           AuthApiFields.USERNAME -> updateState { copy(username = username.copy(error = text)) }
           AuthApiFields.PASSWORD -> updateState { copy(password = password.copy(error = text)) }
           else -> sendEffect(LoginUiEffect.ShowMessage(text))   // reducers stay pure: effects go outside updateState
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
