---
name: kmp-form-validation
description: |
  Forms and input validation for this Kotlin Multiplatform (Android + iOS) template - typed validation rules in the domain (requireNotBlank / requireMinLength / requireChecked chained with flatMap, per-field error enums, <Feature>Validator classes), FormField<T> state in core:presentation, validate-on-first-submit-then-live behaviour, the single FieldChanged(field, value) event, mapping field errors to UiText with arguments, showing backend field errors (DataError.Api) on the right input, and the string-resource naming rule for validation messages. Use this skill whenever building a form, a login/register/profile screen, a validator, a field error, or wiring server-side validation errors into the UI. Trigger on phrases like "form", "validation", "validator", "validate input", "field error", "FormField", "FieldState", "required field", "min length", "terms checkbox", "submit button", "FieldChanged", "server validation error", or "VALIDATION_ERROR".
---

# KMP Forms & Validation

Validation **rules** are domain logic, so they return typed errors (`kmp-clean-architecture`). Turning those errors into text and showing them is presentation (`kmp-presentation-mvi`). This skill connects the two. Types used here: `Result`/`Error` (`kmp-error-handling`), `UiText` (`kmp-presentation-mvi`). Decision: [ADR 0004](../../../docs/adr/0004-patterns-adopted-from-advanced-multi-modular-architecture.md).

---

## 1. Rules (domain)

Generic building blocks live in `core:common` (`validation/Rules.kt`). They are pure functions that return `EmptyResult<E>`, so a field's rules chain with `flatMap` and **the first failing rule wins**:

```kotlin
fun <E : Error> requireNotBlank(value: String, error: E): EmptyResult<E> =
    if (value.isBlank()) Result.Failure(error) else Result.Success(Unit)

fun <E : Error> requireMinLength(value: String, min: Int, error: E): EmptyResult<E> =
    if (value.trim().length < min) Result.Failure(error) else Result.Success(Unit)

fun <E : Error> requireMatches(value: String, regex: Regex, error: E): EmptyResult<E> =
    if (regex.matches(value.trim())) Result.Success(Unit) else Result.Failure(error)

fun <E : Error> requireChecked(value: Boolean, error: E): EmptyResult<E> =
    if (value) Result.Success(Unit) else Result.Failure(error)
```

Each field gets its own error enum, and each form gets one validator in the feature's domain:

```kotlin
// feature:auth:domain — validation/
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

- Limits (`USERNAME_MIN_LENGTH`) are constants on the validator, so presentation can pass the same number into the message.
- The use case that submits the form (`SignInUseCase`) **validates again** before calling the repository. The ViewModel's validation is for user experience, and the use case's is the guarantee.
- Rules never return text. No `UiText`, no `StringResource`, no Compose in the domain.
- No rule registries or `Map<FieldKey, List<Validator<Any>>>`. A validator function per field is typed, needs no casts, and is easy to test.

---

## 2. Field state (`core:presentation`)

```kotlin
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

- **One `FieldChanged(field, value)` event** for all text inputs, keyed by a per-screen `<Screen>Field` enum. Checkbox or switch inputs get their own typed event (`TermsToggled(checked)`), because their value isn't a `String`.
- Text field values that must survive process death go to `SavedStateHandle` (`kmp-presentation-mvi` §Process death). Passwords never do.

---

## 3. Validate on first submit, then live

Users shouldn't see "required" before they've typed anything. Errors appear after the first submit, and from then on they update on every keystroke:

```kotlin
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
        val s = state.value
        updateState {
            copy(
                showErrors = true,
                username = username.copy(error = usernameError(s.username.value)),
                password = password.copy(error = passwordError(s.password.value)),
            )
        }
        if (!state.value.username.isValid || !state.value.password.isValid) return

        viewModelScope.launch {
            updateState { copy(isSubmitting = true) }
            signIn(SignInParams(s.username.value, s.password.value))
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

---

## 4. Messages (`presentation/mapper/`)

```kotlin
internal fun UsernameError.toUiText(): UiText = when (this) {
    UsernameError.REQUIRED -> UiText.Resource(Res.string.auth_validation_username_required)
    UsernameError.TOO_SHORT -> UiText.Resource(Res.string.auth_validation_username_too_short, LoginValidator.USERNAME_MIN_LENGTH)
}
```

```xml
<!-- feature/auth/presentation/src/commonMain/composeResources/values/strings.xml -->
<!-- Validation: <feature>_validation_<field>_<rule> -->
<string name="auth_validation_username_required">Username is required</string>
<string name="auth_validation_username_too_short">Username must be at least %1$d characters</string>
```

The `Screen` shows `field.error?.asString()` in the text field's `supportingText` and sets `isError = field.error != null`. Composables never decide *whether* a field is invalid. That is already in the state.

---

## 5. Backend field errors

A backend can reject input the client accepted (username taken, password policy). It answers with the error envelope, which becomes `DataError.Api(code, message, field)` (`kmp-error-handling`). Handle it in two steps:

1. **Repository** promotes the codes the feature knows to a domain error that names the field as a string. The domain doesn't know the screen's enum:

   ```kotlin
   sealed interface SignInError : Error {
       data object InvalidCredentials : SignInError
       data class InvalidInput(val field: String?, val message: String?) : SignInError
       data class Data(val error: DataError) : SignInError
   }
   // repository: if (e is DataError.Api && e.code == "VALIDATION_ERROR") SignInError.InvalidInput(e.field, e.message) else …
   ```

2. **ViewModel** puts it on the matching field and shows everything else as a message:

   ```kotlin
   private fun applyError(error: SignInError) {
       if (error !is SignInError.InvalidInput) return sendEffect(LoginUiEffect.ShowMessage(error.toMessage()))
       val text = error.message?.let(UiText::Dynamic) ?: UiText.Resource(Res.string.auth_validation_invalid)
       when (error.field) {
           "username" -> updateState { copy(username = username.copy(error = text)) }
           "password" -> updateState { copy(password = password.copy(error = text)) }
           else -> sendEffect(LoginUiEffect.ShowMessage(text))   // reducers stay pure: effects go outside updateState
       }
   }
   ```

`UiText.Dynamic(message)` is allowed **only** here: a backend validation message is written for users. Raw exception text never is.

---

## Checklist: a new form

- [ ] Per-field error enums and a `<Form>Validator` in the feature's domain, built from the `core:common` rules.
- [ ] The submitting use case validates again.
- [ ] `UiState` has a `FormField` per input, `showErrors` and `isSubmitting`. The screen has a `<Screen>Field` enum and one `FieldChanged` event.
- [ ] Errors appear after the first submit, then live.
- [ ] Every error has a `toUiText()` with a `<feature>_validation_<field>_<rule>` string. Limits are passed as arguments, not hard-coded in text.
- [ ] Backend `VALIDATION_ERROR`-style codes land on the right field.
- [ ] Tests: validator rules (`kmp-unit-testing`, including unicode, emoji and whitespace-only input), ViewModel submit/live behaviour (`kmp-unit-testing`), error rendering (`kmp-ui-testing`).
