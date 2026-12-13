# 0012. Validation architecture: typed rules, a form schema, pure reducers

- Status: Accepted (by the owner, 2026-12-09)
- Date: 2026-12-09

## Context and problem statement

Today's validation is four functions in `core:common` (`requireNotBlank`, `requireMinLength`, `requireMatches`, `requireChecked`) that return `EmptyResult`. On top of them is `FormField<T>(value, error)` in `core:presentation` (review C-2, P-1). They can't express:
- a parsed result (age typed as text, submitted as `Int`);
- cross-field rules (confirm password);
- async checks (username availability);
- when errors appear (after submit, after blur);
- a submit button that is enabled only when the form is valid.

Phase 29 builds this, and a `registration` sample shows it in the app (ADR 0013). It is decided here before any code.

## Decision

| Concern | Decision | Pattern |
| --- | --- | --- |
| A rule | `fun interface Validator<in I, out O, out E : Error> { fun validate(input: I): Result<O, E> }`. A rule **returns the parsed value** ("parse, don't validate"): text in, `Int` out. What is submitted is what was validated | Strategy |
| Combining | `then` (pipe into the parsed value, first failure wins), `and` (same input, first failure wins), `all` (collect every failure, e.g. a password checklist), `optional`, `map`. Combined rules are values, reusable and testable alone | Composite, Specification |
| Errors | One `sealed interface ValidationError : Error` in `core:common` for the generic rules (`Required`, `TooShort(min)`, `TooLong(max)`, `NotANumber`, `TooSmall(min)`, `TooLarge(max)`, `InvalidFormat`, `MustMatch`, `TooYoung(minYears)`, …), each carrying its limit. `core:presentation` maps each to **one default message**, in both languages. A form only adds its own business errors | |
| A form | `FormSchema<K>` built with a small typed DSL. `K` is the screen's field enum: `field(Field.AGE, required then int() then atLeast(18))`, `crossField(Field.CONFIRM, dependsOn = Field.PASSWORD) { … }`. No string keys, no reflection, no `Any` in the public API | Builder |
| Form state | `FormState<K>` of `FieldState`s (value, error, touched, dirty, validating) lives in the screen's `UiState`. **Pure reducers** (`onChange`, `onBlur`, `onSubmitAttempt`) return the next state, and re-validate the changed field and its dependents only. No extra `StateFlow`, no base ViewModel | Reducer |
| Derived state | `isValid`, `canSubmit` (valid, no async check pending, not submitting), `firstInvalidField`, `validatedValues()` (typed output, only when valid) are computed, never stored | Derived state |
| When errors show | `ErrorDisplay` per form: `AfterSubmit` (default), `AfterBlur`, `Live`. Untouched fields never show errors before submit | Policy |
| Async checks | The `AsyncValidator` interface is in `core:common`. Its implementation is in the feature's domain, wrapping a use case. The orchestration is in `core:presentation`: it runs only after the sync rules pass, waits a short delay (debounce), cancels the previous check, and shows a `Validating` state. A network failure is its own state, never "invalid" | Decorator |
| UI binding | Design-system inputs stay free of form types. Small adapters in `core:presentation` bind a `FieldState` to `InputField`, `PasswordField` and the others: text, focus → touched, IME next/done, accessibility error announcement | Adapter |
| Server errors | `DataError.Api.fieldErrors` map onto the matching `FieldState.error`s with the backend's own text (`withServerFieldErrors`, KMP-2908) | Mapper |
| The use case | Validates again with the **same** `Validator` values from the feature's domain, so a rule is written once | |

**Not adopted:**
- a form base class;
- annotation or reflection validation (it doesn't behave the same on Kotlin/Native);
- string-keyed rule registries;
- validation libraries (Konform, Akkurate: a dependency for what is a few hundred lines of typed code);
- a form engine that renders UI from the schema.

**Placement:**
- rules, combinators, `ValidationError` and `AsyncValidator` go in `core:common/validation`;
- the schema, state, reducers, default messages, async orchestration and Compose adapters go in `core:presentation/form`;
- the test kit goes in `core:testing`.

## Consequences

- Good: a new generic rule is one rule, one error and one message, each in one place.
- Good: the reducers are pure functions, testable without coroutines or Compose.
- Good: the submitted values are typed and already parsed.
- Bad: more types than a single `FormField`. The skill and the `registration` sample show the whole path.
