---
name: kmp-unit-testing
description: |
  Unit testing for this KMP (Android + iOS) project - an adversarial "how would I break this?" method first (unicode and emoji input, overflow, boundaries, ordering and races, distinct angles only), then kotlin.test in commonTest, Kotest assertions, property-based tests (kotest-property), Turbine, hand-written fakes from feature testing modules, test dispatchers, TestClock, SavedStateHandle, and an optional mutation-testing pass only when asked. A unit test has no I/O: no disk, network, database, real clock or real concurrency. Use it when writing or reviewing tests for ViewModels, validators, mappers, use cases, formatters or any pure logic. Trigger on "unit test", "test the ViewModel", "test this logic", "fake repository", "Turbine", "UnconfinedTestDispatcher", "StandardTestDispatcher", "runTest", "kotlin.test", "commonTest", "TestClock", "TestAppDispatchers", "property test", "checkAll", "Arb", "test the validator", "test the mapper", or "test the use case".
---

# KMP Unit Testing

> For integration tests (Room, `MockEngine`, files), see **kmp-integration-testing**; for Compose UI tests, **kmp-ui-testing**; for Flow-specific test patterns (readiness signals, `backgroundScope`, virtual time), **kotlin-flows** [Testing](../kotlin-flows/SKILL.md#testing); for coroutine test rules, **kotlin-coroutines** [Testing](../kotlin-coroutines/SKILL.md#testing).

Rules in this skill carry a level, so you know which ones are negotiable:

| Tag | Meaning |
|---|---|
| **[Kotlin]** | General Kotlin / kotlinx testing behavior or best practice: true in any Kotlin project |
| **[KMP]** | What changes because tests must compile and run on Android **and** iOS |
| **[Project]** | A mandatory rule of this project, often enforced by the build (Detekt, Konsist, Kover, module checks) |

The adversarial methodology below (Steps 1–5 and the break-vector catalogue) is general: it applies to any unit, in any project.

How to read its examples:
- **`(live code)`** marks code that exists in the `core:*` modules, which every project keeps.
- **`feature/articles`** examples (`ArticleListViewModelTest`, `FakeArticleRepository`, `anArticle`) come from the reference feature. A project builds its first feature from it, then deletes it; the examples stay valid as the shape to copy. The pattern holds for every feature; the names are the reference feature's.
- Every other class name (`LoginViewModel`, `EmailValidator`, `EditProfileViewModel`, …) is **illustrative**.

Versions in use when this skill was last checked: kotlinx-coroutines 1.11.0, Kotest 6.2.7, Turbine 1.2.1. Your project's `gradle/libs.versions.toml` is authoritative; never trust a version number from this text.

---

## Principles

- **[Testing] Break it before you test it:** walk the break-vector catalogue, one test per distinct angle ([Core methodology](#core-methodology--test-as-someone-who-wants-to-break-the-code)).
- **[Testing] A unit test has no I/O:** no disk, network, database, real clock or real concurrency ([What is a unit test](#what-is-a-unit-test-sharp-definition)).
- **[Project] Hand-written fakes, never mocks,** shared from the feature's `:testing` module ([Fakes, not mocks](#fakes-not-mocks)).
- **[Project] Time and threads are injected:** `TestAppDispatchers`, `TestClock`, `runViewModelTest` ([Dispatchers and time](#dispatchers-and-time), [ViewModel test setup](#viewmodel-test-setup)).

---

## Core methodology — test as someone who wants to break the code

**Read this before anything else in this skill. It applies to every test you write, for every class and every function, and it comes before any question of setup, libraries, or syntax.**

Before writing a single test for a unit, switch roles. You are not the author demonstrating that the code works. You are an adversary who has been handed this code and paid to make it produce a wrong answer, crash, hang, or corrupt its state. Assume a bug is in there. Your job is to find the input, ordering, or collaborator response that exposes it.

Three rules govern everything below:

1. **Adversary first.** Enumerate break vectors *in writing* before you write any test code. The happy path is not a starting point — it is one line item in the list.
2. **Creative exhaustion.** The obvious edge cases are the ones the author already handled. The bugs live in the cases nobody imagined: emoji in a name field, an `Int` that wraps, a clock that goes backwards, a response arriving after the screen moved on. Hunt those deliberately.
3. **One angle per test.** Every test must attack the unit from an angle no other test covers. A suite of twenty tests that all fail for the same reason is one test with nineteen copies.

### Step 1 — Map the attack surface

List, explicitly:

- Every public `fun` and every parameter it takes.
- Every observable state field and every emitted event.
- Every branch of every return value (`Result.Success` / each error variant).
- Every collaborator, and every outcome that collaborator can produce.
- Every implicit input: `SavedStateHandle` contents, injected `Clock`, locale, default parameter values.

### Step 2 — For each item, ask: "How would I break this?"

Write the break vectors down as a plain list first — prose, not code. Keep asking until the list stops growing. Only then start writing `@Test` methods, one per surviving vector.

Useful adversary prompts to run over each item:

- What input makes this method's assumption about its argument false?
- What value is legal for the type but illegal for the domain?
- What happens at exactly the boundary, and one step past it?
- What if this arrives twice? Out of order? Never?
- What if the collaborator succeeds but returns nothing useful?
- What would a malicious or careless user paste into this field?

### Step 3 — The break-vector catalogue

Walk this every time you test a unit. Not every category applies to every unit — but you must *consider* each one and consciously skip it, not forget it.

**Text and string input**

- Empty string; whitespace-only; only newlines or tabs; leading/trailing whitespace.
- **Emoji**, including multi-codepoint ones: in Kotlin `"👍🏽".length == 4` (thumbs-up + skin-tone modifier) and `"👨‍👩‍👧‍👦".length == 11` (ZWJ family). Any `length` check, `substring`, truncation, initials-extraction, or character counter is a break vector — assert that a ZWJ sequence is never sliced in half and that a name field of `"😀😀😀"` is not reported as 6 characters.
- Non-Latin scripts: Arabic/Hebrew (RTL), CJK, Cyrillic, Devanagari.
- Combining characters: `"é"` (U+00E9) vs `"é"` (`e` + U+0301) — unequal strings that render identically. Any equality, dedup, or search logic must be tested with both.
- Case folding: `"ß".uppercase() == "SS"` changes the string length. Common `lowercase()` / `uppercase()` are locale-invariant, so Turkish dotless `ı` only breaks code that goes through a platform formatter or locale-aware API in an `actual` (`NSLocale`, `java.util.Locale`) — test those paths on both platforms.
- Very long input (10k chars) and input exactly at the max-length boundary, one below, one above.
- Control characters (U+0000), zero-width space (U+200B), bidi override characters (U+202E).
- Strings that look like other types: `"007"`, `"1e5"`, `"0x10"`, `"NaN"`, `"Infinity"`, `"+49"`, `"  12  "`, `"1,5"` vs `"1.5"`.
- Format-string and path shapes for anything interpolated or formatted: `"%s"`, `"{0}"`, `"../.."`, HTML/Markdown, quotes and backslashes.
- Homoglyphs (Cyrillic `а` U+0430 vs Latin `a` U+0061) wherever uniqueness or dedup matters.

**Numbers and arithmetic**

- `0`, `1`, `-1`, and both sides of every domain boundary (min-1, min, max, max+1).
- **Overflow.** `Int.MAX_VALUE + 1` wraps silently to a negative number in Kotlin — no exception. Every sum, counter, accumulator, multiplication, page-offset (`page * pageSize`), byte-size total, or duration in millis is a break vector. Test with `Int.MAX_VALUE`, `Int.MIN_VALUE`, `Long.MAX_VALUE`.
- `abs(Int.MIN_VALUE)` is still `Int.MIN_VALUE` (negative).
- Integer division truncation, and negative modulo: `-7 % 3 == -1`, not `2` — breaks round-robin and index-wrapping logic.
- Division by zero: `Int` throws, `Double` yields `Infinity`.
- Floating point: `NaN != NaN` (silently breaks `equals`, `distinctUntilChanged`, sorting, and `contains`), `+Infinity`/`-Infinity`, `-0.0 == 0.0` but `(-0.0).equals(0.0)` is false, `0.1 + 0.2 != 0.3`.
- Money or precise decimals held in a `Double` at all — test the rounding boundary (`2.675`), and flag the design.
- Negative values where only non-negative is meaningful (quantity, page size, duration).
- Unit confusion: seconds vs millis, bytes vs KB, percent as `0.5` vs `50`.

**Collections**

- Empty; single element; exactly page-size; page-size + 1.
- Duplicates; all elements identical; elements differing only by case or unicode normalization.
- Unsorted input where sorted order is assumed; ties in a sort (is it stable?).
- Nulls inside a list that Kotlin's types claim is non-null (JSON deserialization does this).
- Very large collections where an O(n^2) path would hang.
- The unit returning a mutable reference the caller can corrupt.

**Time and dates**

- A fake `Clock` that returns the *same* instant on two consecutive calls.
- A clock that goes **backwards** (NTP correction) — any "elapsed" or "expires at" logic.
- DST transitions: a 23-hour day and a 25-hour day; leap day Feb 29; year rollover.
- Epoch 0, negative timestamps, far-future timestamps.
- Exactly-at-midnight, exactly-at-expiry (`expiresAt == now` — is it expired?).
- Timezone mismatch between the stored instant and the formatted output.

**State machine, ordering, and lifecycle**

- The same action dispatched twice in a row (double-tap submit) — idempotency.
- An action arriving while the unit is already loading / a request is in flight.
- A slow result arriving *after* the state has already moved on (a stale response must not overwrite).
- Cancellation mid-flight, then retry.
- Every ordering of loading -> success -> error, including error -> retry -> success.
- Restoration from `SavedStateHandle` after process death, including death *in the middle* of a flow.
- The initial state, before any action is dispatched.

**Collaborators**

- **Every** error branch of every collaborator — each `DataError` variant individually, not one representative.
- The collaborator throwing an exception instead of returning `Result.Failure`. **[Project]** In this project, expected failures are `Result.Failure` values, and fakes return them (`nextResult`). A throw from a collaborator is a bug: it must propagate (crash to `CrashReporter`), so the unit must not catch it. Test the opposite at the error boundary instead: a `safe*Call` or data source rethrows `CancellationException` and maps every expected exception to its `DataError` (`kotlin-coroutines` [Cancellation Safety](../kotlin-coroutines/SKILL.md#cancellation-safety)).
- Success with a degenerate payload: empty list, blank strings, all-null optional fields.
- A `Flow` collaborator that completes without emitting, or emits the same value twice.

### Step 4 — Distinct angles only

> **Two tests are redundant if a single change to the production code would make both fail for the same reason.**

Before you commit to a test, name the specific behavior, branch, or line that this test — and only this test — guards. If you cannot name it, the test does not earn its place.

| Redundant | Distinct |
|---|---|
| `empty email is invalid` + `blank email is invalid` when the validator treats both through one branch | `empty email is invalid` + `whitespace-only email is invalid` when the validator trims first — two different branches |
| Three tests asserting the same error state for three `DataError` variants that map to one message | One test per variant when each maps to a different message; otherwise one table-driven test |
| `loads notes` + `loads notes and shows them` | `loads notes` + `keeps previous notes when the refresh fails` |
| Two tests differing only in the value of a field the unit never reads | One test; vary the field only where the unit reads it |

Use a **table-driven test** when you have **one angle across many data points** (twelve invalid email shapes, all hitting the same rejection branch). `kotlin.test` has no `@ParameterizedTest`, so loop over the inputs and name the failing input in the assertion:

```kotlin
// Illustrative validator
@Test
fun validateEmail_rejectsEveryMalformedShape() {
    listOf("", "   ", "no-at-sign", "@no-local", "a@b", "a@@b.com").forEach { email ->
        withClue("email=\"$email\"") {
            validator.validateEmail(email) shouldBe Result.Failure(EmailError.INVALID_FORMAT)
        }
    }
}
```

Do not use it to smuggle several genuinely different angles into one method — those deserve their own names, because the test name is the documentation of the break vector.

### Step 5 — Stop condition

The suite is complete when **you cannot name another way to break the unit without changing its public contract.**

If a break vector you can name is not observable through the public surface, the answer is usually that the unit needs a new observation point — not that the vector should be dropped.

To *prove* you stopped at the right point, an optional mutation-testing pass (see [Optional verification](#optional-verification--mutation-testing)) is the strongest available check — run it when the user explicitly asks.

---

## What is a unit test (sharp definition)

A unit test:

- Runs entirely in-process, in memory.
- Does **no I/O** — no disk, no network, no database, no real system clock (use a fake `Clock`), no real concurrency primitives.
- Is independent of every other test, runs in milliseconds.
- May wire as many real classes together as is convenient, **as long as none of them cross those boundaries**.

Examples:

- ✅ `LoginViewModel` + real `LoginValidator` + real `EmailNormalizer` + fake `AuthRepository` → unit.
- ❌ `LoginViewModel` + real `AuthRepository` over Ktor `MockEngine` → integration (network boundary).
- ❌ `UserDao` + in-memory Room → integration (real SQLite engine).

### When to switch to a different skill

- The test crosses an I/O / process / external-state boundary (Room, `MockEngine`, real `Clock`, file system) → use **kmp-integration-testing**.
- The test exercises Compose UI on a device or simulator → use **kmp-ui-testing**.

---

## Tools

Which libraries are allowed is decided in `kmp-project-conventions` [Approved stack](../kmp-project-conventions/SKILL.md#7-approved-stack). This table shows how they are used for unit tests:

| Concern | Tool | Comes from |
|---|---|---|
| Test structure | `kotlin.test`: `@Test`, `@BeforeTest`, `@AfterTest`, `@Ignore` | `kmp.library` (every module's `commonTest`) |
| Assertions | **Kotest assertions** (`kotest-assertions-core`): `shouldBe`, `shouldContainExactly`, `shouldBeNull`, `shouldThrow`, `withClue` | `kmp.library` |
| Property-based tests | **`kotest-property`**: `checkAll(Arb.int(), …) { }`, `Arb.bind`, `Arb.element`, `Arb.list`, `.map`, `.filter` ([Property-based tests](#property-based-tests)) | `kmp.library` |
| Flow / StateFlow | Turbine (`.test { awaitItem() }`) | `commonTest { implementation(projects.core.testing) }` |
| Coroutines | `kotlinx-coroutines-test`: `runTest`, `UnconfinedTestDispatcher`, `StandardTestDispatcher` | `core:testing` |
| Threads | `TestAppDispatchers(dispatcher)`: `main`, `io` and `default` all point at the one test dispatcher | `core:testing` |
| Time | `TestClock(now = TestClock.DEFAULT_INSTANT)`: a `kotlin.time.Clock` that only moves when the test moves it (`advanceBy(duration)`, or set `now`, also **backwards**); the default is 2026-01-01T00:00:00Z | `core:testing` |
| Domain fakes and builders | `Fake<Noun>Repository`, `a<Model>(…)` | `:feature:<name>:testing` |
| Validators | `shouldAccept(input to output)`, `shouldReject(input to error)`, `shouldRejectAll(inputs)`, `assertValid`, `assertInvalid`; `AdversarialInputs` (`blank`, `emoji`, `rightToLeft`, `numbersThatOverflowOrLookLikeNumbers`, `leapDays`); `FakeAsyncValidator` (`result`, `calls`, `hold` to keep a check running) | `core:testing` (`validation/`) |

**[Project]** `core:testing` is test-only: only test source sets may depend on it (`kmp-module-structure`). Its `api` also brings the integration helpers (`TestServer`/`testHttpClient`, in-memory Room); a unit test simply doesn't use them ([What is a unit test](#what-is-a-unit-test-sharp-definition)).

Everything is multiplatform and lives in `commonTest`. Nothing JVM-only: no `org.junit.*`, no JUnit 4 rules, no JUnit 5 annotations (`@BeforeEach`, `@AfterEach`, `@Nested`, `@ParameterizedTest`, `@DisplayName`), no MockK/Mockito, no `java.*`. Instead of `@ParameterizedTest`, write one table-driven test that loops over the inputs and wraps each assertion in `withClue` ([Step 4](#step-4--distinct-angles-only)). Instead of `@Nested`, use one test class per behavior group.

A validator is a table: one row per input, plus the `AdversarialInputs` groups that apply to the field (**kmp-form-validation**):

```kotlin
// feature/registration/domain — RegistrationRulesTest (live code, abridged: the other rows and rules)
RegistrationRules.username.shouldAccept(
    "  Ada_Lovelace " to "ada_lovelace",
    "abcdefgh" to "abcdefgh", // exactly the minimum
)
RegistrationRules.username.shouldReject(
    "abcdefg" to ValidationError.TooShort(8),
    "ada lovelace" to ProfileRuleError.UsernameCharacters,
)
RegistrationRules.username.shouldRejectAll(AdversarialInputs.blank)
```

An async check is tested on virtual time: `advanceUntilIdle()` (or `advanceTimeBy`) runs the debounce, and the fake records what was checked (live: `CreateProfileViewModelTest.aTakenUsername_isCheckedAfterTheDebounce_andShownOnItsField`).

**[Project] Test names** read as sentences in the form `thing_doesSomething_whenCondition` (`whileTheFirstLoadRuns_theScreenShowsLoading`, `aSecondRefresh_whileOneRuns_isIgnored`). Detekt's `FunctionNaming` is switched off for test source sets for exactly this (`config/detekt/detekt.yml`). Use it in `commonTest`, rather than backticked names with spaces.

## Where unit tests live and how they run

Unit tests live in **`commonTest`** of the module under test and run on both platforms from the same source:

| Run on | Command |
|---|---|
| Android (host JVM, no device) | `./gradlew :feature:articles:presentation:testAndroidHostTest` |
| iOS simulator | `./gradlew :feature:articles:presentation:iosSimulatorArm64Test` |
| Every target | `./gradlew :feature:articles:presentation:allTests` |

A unit test is done only when it passes on **both** Android and iOS. Host tests are enabled by the `kmp.library` convention plugin (`withHostTest`, `kmp-build-logic`).

**[Project] Who runs what.** CI (`.github/workflows/ci.yml`, `ubuntu-latest`) runs `./gradlew check` (host tests, Konsist, Kover and every other JVM gate) and the debug build on every PR; so does the pre-push hook (`lefthook install`). The iOS tests need macOS: they run in the `iOS` workflow (`.github/workflows/ios.yml`) nightly, by hand and on PRs labelled `ios`, or locally with `iosSimulatorArm64Test` on a Mac. Label a PR `ios` when it changes shared code, or an iOS-only failure is caught only by the next nightly run; the PR run then tests only the modules the change can break (**kmp-build-logic**, "Affected modules").

**[Project] Coverage.** `./gradlew check` enforces a merged Kover floor in `:coverage`. A new module's tests count only after the module is added there (`kover(projects.feature.<name>.…)` in `coverage/build.gradle.kts`; see `kmp-kover-setup`).

---

## ViewModel test setup

```kotlin
// feature/articles — ArticleListViewModelTest (live code, abridged)
@OptIn(ExperimentalCoroutinesApi::class)
class ArticleListViewModelTest {
    private val repository = FakeArticleRepository()
    private val noInternet = ArticlesError.Data(DataError.Network.NO_INTERNET)
    private val messages = UserMessageController()

    private fun viewModel() = ArticleListViewModel(
        GetArticlesUseCase(repository),
        messages,
    )

    private val ArticleListViewModel.ids: List<Long> get() = state.value.articles.items.contentOrNull().orEmpty().map { it.id }
    // …
}
```

- `FakeArticleRepository` comes from `:feature:articles:testing`. The use cases are the real ones: they are pure logic, so faking them would only hide bugs. `UserMessageController` is the real one too: it is a plain queue, and the test reads it.
- **[Project] Every ViewModel test runs in `runViewModelTest { }`** (`core:testing`, live): it replaces `Dispatchers.Main` with an `UnconfinedTestDispatcher` on the test's scheduler for the length of the test, resets it after, and passes `TestAppDispatchers` on the same scheduler (`runViewModelTest { dispatchers -> … }`) for collaborators that switch threads. No `@BeforeTest setMain` / `@AfterTest resetMain` boilerplate.
- **[Kotlin]** `UnconfinedTestDispatcher` as Main runs `viewModelScope` work eagerly, so after `onEvent(...)` returns, everything that didn't suspend on a collaborator has already happened. No `advanceUntilIdle()` after every event. Virtual time is shared with the test.
- **[Kotlin]** Use `StandardTestDispatcher` (plus `runCurrent()`/`advanceTimeBy()`) only when the waiting happens **inside the class under test**: a `delay`, a `debounce`, a retry backoff (`kotlin-flows` [Testing](../kotlin-flows/SKILL.md#testing)). Inside `runViewModelTest`, `Dispatchers.setMain(StandardTestDispatcher(testScheduler))` switches for one test, and the harness still resets Main (live: `refreshTwiceInOneTick_callsTheUseCaseOnce`). To see a state *between* a command's start and its result, gate the fake instead ([Intermediate states](#intermediate-states-loading-before-the-result)).
- **[Kotlin]** Classes that are not ViewModels receive `TestAppDispatchers(StandardTestDispatcher(testScheduler))` ([Dispatchers and time](#dispatchers-and-time)).
- **[KMP]** `kotlin.test` and the coroutines test APIs work on iOS too, so this setup runs unchanged on both platforms.

---

## Asserting state

**[Project]** With `UnconfinedTestDispatcher` as Main, this project's tests read the **end state** directly from `vm.state.value` (live code):

```kotlin
@Test
fun aFailureWithNothingCached_fillsTheScreen_andRetryClearsIt() = runViewModelTest {
    repository.nextResult = Result.Failure(noInternet)
    val vm = viewModel()

    vm.state.value.articles shouldBe LoadState.Error(DataError.Network.NO_INTERNET.toMessage())

    repository.nextResult = Result.Success(Unit)
    repository.articles.value = listOf(anArticle(id = 1))
    vm.onEvent(ArticleListUiEvent.Refresh)

    vm.state.value.articles.shouldBeInstanceOf<LoadState.Content<*>>()
    repository.calls shouldBe listOf(REFRESH_IF_STALE, REFRESH)
}
```

`LoadState.Error` holds a `UiText`, compared by value. Use **`vm.test { states; effects }`** ([Testing effects](#testing-effects)) when the *sequence* of states is the behavior. `StateFlow` conflates: a collector sees only the states it was scheduled for. To read the latest state inside `test { }`, use `states.expectMostRecentItem()`. For a state that exists only between two steps, gate the fake (next section).

### Intermediate states (loading before the result)

A fake that answers at once never shows "loading": the flag goes up and down before anyone looks, and `StateFlow` conflates the two emissions. Make the in-between state exist by **holding the command in the fake** with a `gate`, then release it: while the gate is set, every command suspends until it is completed (this is how `FakeArticleRepository` and `ArticleListViewModelTest` work):

```kotlin
// live code
@Test
fun whileTheFirstLoadRuns_theScreenShowsLoading() = runViewModelTest {
    repository.gate = CompletableDeferred()
    val vm = viewModel()

    vm.state.value.articles.items shouldBe LoadState.Loading
    repository.articles.value = listOf(anArticle(id = 1))
    repository.gate?.complete(Unit)

    vm.ids.size shouldBe 1
}
```

With a gate, a sequence reads well in `vm.test { }`: each `states.awaitItem()` is the next distinct state (live: `aRefreshThatEmptiesTheFeed_showsLoading_thenEmpty`). The same gate tests guards ("a second `Refresh` while one runs is ignored": hold the first, send the second, assert `repository.calls`; live: `aSecondRefresh_whileOneRuns_isIgnored`). Reach for `StandardTestDispatcher` + `runCurrent()`/`advanceTimeBy()` only when the waiting happens inside the class under test (a `delay`, a debounce), not in a collaborator.

## Testing effects

Effects go through `MviViewModel`'s buffered `Channel` (`kotlin-flows` [Channel](../kotlin-flows/SKILL.md#channel-for-one-off-effects-this-projects-effect-pipe)). **`viewModel.test { }`** (`core:testing`, live) collects state and effects together on Turbine; send the event **inside** it:

```kotlin
// live code
@Test
fun clickingAnArticle_opensIt() = runViewModelTest {
    val vm = viewModel()

    vm.test {
        vm.onEvent(ArticleListUiEvent.ArticleClicked(41_033))
        effects.awaitItem() shouldBe ArticleListUiEffect.OpenArticle(41_033)
    }
}
```

- Every effect must be consumed (`effects.awaitItem()`): an unexpected one fails the test. Unread states are ignored. `effects.expectNoEvents()` asserts that nothing was sent (live: `readOnSite_withoutAnArticle_doesNothing`).
- An effect is delivered at most once, to one collector, and is not replayed (`MviViewModelTest`); a test that collects `effects` twice splits them.

**User messages are not effects.** Read the real `UserMessageController` the ViewModel was given:

```kotlin
// live code
@Test
fun aFailureWithACachedList_isAMessage_andTheListStays() = runViewModelTest {
    repository.articles.value = listOf(anArticle(id = 1))
    val vm = viewModel()
    repository.nextResult = Result.Failure(noInternet)

    vm.onEvent(ArticleListUiEvent.Refresh)

    messages.current.first() shouldBe UserMessage(DataError.Network.NO_INTERNET.toMessage())
    vm.ids shouldBe listOf(1L)
}
```

---

## Fakes, not mocks

Every repository, data source and service collaborator is replaced with a **hand-written fake**: a working in-memory implementation of the real interface. A feature's domain fakes and builders live in `:feature:<name>:testing`, and cross-cutting ones live in `:core:testing`, so many test modules can reuse them.

```kotlin
// :feature:articles:testing — FakeArticleRepository.kt (live code, abridged: KDoc and some overrides left out)
class FakeArticleRepository(initial: List<Article> = emptyList()) : ArticleRepository {
    val articles = MutableStateFlow(initial)
    val endReached = MutableStateFlow(false)
    var nextResult: EmptyResult<ArticlesError> = Result.Success(Unit)
    var nextPage: List<Article> = emptyList()
    var gate: CompletableDeferred<Unit>? = null
    var readGate: CompletableDeferred<Unit>? = null
    var changeGate: CompletableDeferred<Unit>? = null
    val calls = mutableListOf<String>()

    private val pager = object : Pager<Article, ArticlesError> {
        override val data: Flow<PagedData<Article>> = flow {
            readGate?.await()
            emitAll(combine(articles, endReached, ::PagedData).withLateChanges())
        }

        override suspend fun refresh() = command(REFRESH)
        // …
    }

    override fun pagedArticles(): Pager<Article, ArticlesError> = pager
    // …
    private suspend fun command(name: String): EmptyResult<ArticlesError> {
        calls += name
        gate?.await()
        return nextResult
    }

    companion object {
        const val REFRESH = "refresh"
        const val REFRESH_IF_STALE = "refreshIfStale"
        const val LOAD_NEXT_PAGE = "loadNextPage"
    }
}

// ArticleBuilders.kt (live code, abridged)
fun anArticle(
    id: Long = 1,
    title: String = "Article $id",
    // … summary, imageUrl, siteName, url, publishedAt
) = Article(id, title, summary, imageUrl, siteName, url, publishedAt)
```

- `articles` and `endReached` drive observers; `nextResult` makes commands fail; `nextPage` is what a successful `loadNextPage` appends; `gate` holds commands ([Intermediate states](#intermediate-states-loading-before-the-result)); `readGate` holds the first local read; `changeGate` makes running observers hear of a write late, as Room does; `calls` records what was asked, for guard tests. Call names are constants, not literals in tests.
- `anArticle` is a builder with readable defaults: a test overrides only what it is about.

**[Project]** A fake for a feature's repository lives in that feature's `:testing` module (`commonMain` of a test-only module), next to the builders, so the presentation tests, the composeApp UI test and other features can reuse it. Its shape is this project's: observed values as `MutableStateFlow`s, `nextResult` for every command, a `gate`, a `calls` log with constant names.

A fake mirrors the real failure modes (`nextResult` can be any `<Feature>Error`); it never swallows a failure and answers success.

Why fakes win:
- Tests check **behavior** (resulting state, emitted values), not call patterns.
- When the interface changes, the fake stops compiling, so tests can't silently drift from the real contract.
- One fake serves dozens of tests; mocks repeat their setup in every test.

**MockK and Mockito don't run on iOS**: they rely on JVM bytecode manipulation, which Kotlin/Native doesn't have, so a `commonTest` that uses them can't compile for iOS. They are not used anywhere, `androidHostTest` included. If a collaborator's type isn't yours (a platform or library class), **wrap it in an interface you own and fake that**: the wrapper is also what production code should depend on. **Mokkery** (KMP-compatible) is the last resort, only for a type you don't own and can't reasonably wrap. **[Project]** It is in the approved stack (`kmp-project-conventions`) but not in this project's version catalog: the first module that needs it adds it through the `kmp-build-logic` "add a library" workflow.

---

## A unit is not a single class

The "unit" is a **unit of logical behavior**, not a single file. A unit test of `LoginViewModel` may instantiate the real `LoginValidator`, real `EmailNormalizer`, and real `PasswordRulesProvider` — all of them are pure logic and stay within the unit-test boundaries. Don't extract a fake just to satisfy an imaginary "one class per test" purity rule.

Rule of thumb: if a collaborator is pure logic and cheap to construct, **use the real thing**. Only fake collaborators that would cross an I/O boundary.

---

## Platform-specific unit tests are still unit tests

If a class lives in `androidMain` or `iosMain` and needs platform types but does **no I/O** (e.g., a pure helper around `Uri` / `NSURL` parsing), its test lives in the matching platform test source set and is still a unit test by this skill's definition:

| Code under test | Test source set | Runs via |
|---|---|---|
| `commonMain` | `commonTest` | Android host JVM + iOS simulator |
| `androidMain`, needs Android framework | `androidDeviceTest` (the module applies the opt-in `convention.android.device.test` plugin) | `connectedAndroidDeviceTest` (device/emulator) |
| `androidMain`, plain JVM types only | `androidHostTest` | `testAndroidHostTest` |
| `iosMain` | `iosTest` | `iosSimulatorArm64Test` |

Don't force Android-framework code onto the JVM by adding shadows or Robolectric — run it on a device.

This is rare. Most genuine units are `commonMain` code tested from `commonTest`. When an `expect`/`actual` pair has logic in both actuals, test the shared contract once in `commonTest` so the same assertions run against both implementations.

---

## SavedStateHandle in tests

Construct it directly with a map. No mocking needed, and it works in `commonTest`. The type comes from JetBrains' `lifecycle-viewmodel-savedstate`, which the `cmp.feature` plugin adds. No ViewModel in this project uses it yet, so the example is illustrative:

```kotlin
val vm = EditProfileViewModel(SavedStateHandle(mapOf("name" to "Ada")), /* fakes */)
vm.state.value.name shouldBe "Ada"
```

This is also how to test **restoration after process death**: put the values the ViewModel saved into the handle, build a new ViewModel with it, and assert the restored state. Test the other direction too: send `NameChanged("Bo")` and assert `savedState.get<String>("name") shouldBe "Bo"`. The test runs on iOS as well, even though only Android restores the handle at runtime (`kmp-presentation-mvi` [Process death](../kmp-presentation-mvi/SKILL.md#process-death)).

---

## Dispatchers and time

**[Project]** Production code never references `Dispatchers.*` or `Clock.System` (`kmp-project-conventions` golden rule 7; Konsist fails the build). Tests therefore pass:
- `TestAppDispatchers(StandardTestDispatcher(testScheduler))` to classes that switch threads, so their `withContext`/`flowOn` run on the test scheduler and virtual time;
- `TestClock()` to anything that reads the time (cache TTLs, "updated 5 min ago", "refresh only if stale"). Move it with `advanceBy(…)`, or set `now` directly, including **backwards**, for the time vectors in [Step 3](#step-3--the-break-vector-catalogue).

```kotlin
// Illustrative
@Test
fun cacheIsStale_exactlyAtTheTtl_andNotBefore() = runTest {
    val clock = TestClock()
    val policy = CachePolicy(clock, ttl = 10.minutes)
    val stored = clock.now()

    clock.advanceBy(10.minutes - 1.milliseconds)
    policy.isStale(stored) shouldBe false
    clock.advanceBy(1.milliseconds)
    policy.isStale(stored) shouldBe true
}
```

ViewModels only need `runViewModelTest`. A class that starts a hot coroutine in a scope you pass (`stateIn(appScope, Eagerly, …)`) gets **`backgroundScope`** as that scope (`kotlin-flows` [Testing](../kotlin-flows/SKILL.md#testing)).

---

## Property-based tests

**[Project]** Some code has a rule that holds for **every** input: an amount shown and typed back in is the same amount; whatever the user types, only the last query's results land; writes are sent in order. A property test states that rule and checks it on 1,000 random inputs (`kotest-property`, ADR 0028). Write one when the rule is a round trip (format then parse, encode then decode), an order or limit (sorted, never wraps around, at most N), or "no input makes it throw"; keep the example tests, which say what the output looks like.

```kotlin
// core/common — RulesPropertyTest (live code, abridged)
@Test
fun anyInt_typedWithSpacesAndASign_readsBackAsItself() = runTest {
    checkAll(Arb.int(), spaces, spaces) { value, before, after ->
        val sign = if (value >= 0) "+" else ""

        Rules.int().validate("$before$value$after") shouldBe Result.Success(value)
        Rules.int().validate("$sign$value") shouldBe Result.Success(value)
    }
}
```

- **Shape:** `<Subject>PropertyTest` next to `<Subject>Test`; `@Test fun … = runTest { checkAll(…) { } }` (`checkAll` suspends, and `runTest`'s virtual time also drives code with a debounce, like `PagedSearchPropertyTest`). Each test states one rule, in its name. It is a unit test: no I/O.
- **Generators describe the real input.** A few locales, not all; one hour field in a time pattern; `Arb.numericDouble` when `NaN` is outside the contract. When a property fails on input the code never gets, fix the generator, not the code; say why in a comment.
- **Expected values come from the rule, not the implementation**: rebuild the input another way (group a number by hand and check `Normalize.number` undoes it), or compare two runs (`withHourCycle` twice changes nothing more).
- **A failure prints the shrunk input and `Repeat this test by using seed …`.** Fix the bug, then pin the shrunk input in the example test, with a comment naming the property that found it: the example reads clearly and doesn't depend on a seed. Live: `MoneyFormatTest.a_grouping_separator_equal_to_the_decimal_one_is_dropped_so_the_amount_reads_back`.
- **Check the property bites:** break the code on purpose once (drop the cancellation, swap a sign) and see it fail.

---

## Optional verification — mutation testing

> `kotlin-mutation-testing` is an external skill and is **not installed in this repo**. If it isn't available, skip this section.

Once a class's `@Test` methods are written and green, a mutation-testing pass is the strongest way to prove the suite from [Core methodology](#core-methodology--test-as-someone-who-wants-to-break-the-code) is actually complete — it breaks the production code and checks the suite catches the break. It is **not run automatically**: invoke the `kotlin-mutation-testing` skill on the test class only when the user explicitly asks for a mutation test (or you want a deeper confidence check and the user is on board). Writing ordinary unit tests does not require it.

When you do run it:

1. Confirm the production files the test exercises are clean in git (`kotlin-mutation-testing` requires this for safe restore).
2. Run `kotlin-mutation-testing` end-to-end on the test class.
3. For every **survived** mutation in the report:
   - Read the "why the test missed it" line.
   - Either revise the offending test so the mutation would now be killed, or add a new test that catches that break vector.
4. Re-run `kotlin-mutation-testing` on just the revised tests until every mutation is killed (or correctly skipped per that skill's rules).
5. Report to the user: which tests were healthy on first pass, which needed revision, and what the revisions covered.

**[Project]** Phase 31 (KMP-3106) ran one scripted pass over the host-tested code of `core:common` and `core:presentation` (106 operator mutants, composables excluded as in Kover): 10 survivors were real gaps (public defaults and inclusive boundaries) and got tests; 1 is an equivalent mutant, explained in a comment next to it (`AsyncChecks`). Defaults of a public type and the edge of an inclusive range are the usual blind spots: assert them.

If a mutation survives because the production behavior it changes is not observable through the public API, the answer is usually that the unit needs a new public observation point — not that the test should be loosened.

---

## Flaky tests

**[Project]** ADR 0008. A test that sometimes fails without a code change is a bug, in the test or in the code:
- **CI retries host tests once** (`org.gradle.test-retry`, applied by `kmp.library` only when `CI=true`). A test that passed only on the retry shows as a "Flaky test" warning on the PR (`scripts/flaky-tests.mjs`). Treat the warning as a bug report, not as noise.
- **Locally there is no retry.** Reproduce with `--rerun-tasks` in a loop and look for the usual causes: a real clock or real dispatcher in a unit test, shared mutable state between tests, unordered collections, test order, or a `delay` racing a coroutine.
- **Quarantine** only when the fix can't be made now. Open an issue, then:
  ```kotlin
  // Quarantined: https://github.com/<owner>/<repo>/issues/<n>
  @Ignore
  @Test
  fun …
  ```
  `CodingRulesTest.ignoredTests_areQuarantined_withAnIssue` fails on any `@Ignore` without that line above it. Closing the issue means removing the `@Ignore`.
- Device and iOS simulator tests have no automatic retry: re-run the job once by hand. A test that fails twice is investigated or quarantined.
- **Never** retry inside the test, raise a timeout until it passes, or delete it.

---

## Naming

| Thing | Pattern | Example |
| --- | --- | --- |
| Test class | `<ClassUnderTest>Test` | `ArticleListViewModelTest`, `ResultTest` |
| Test function | the behavior as a sentence, lowerCamelCase, `_` between clauses | `aFailureWithNothingCached_fillsTheScreen_andRetryClearsIt` |
| Fake | `Fake<Interface>` in `:feature:<name>:testing` | `FakeArticleRepository` |
| Builder | `a<Model>()` / `an<Model>()` with defaults | `anArticle(id = 1)` |
| Recorded call name | a constant in the fake's `companion object` | `FakeArticleRepository.REFRESH_IF_STALE` |
| Shared test double | `Test<Thing>` in `core:testing` | `TestClock`, `TestAppDispatchers` |

---

## Anti-patterns

| Anti-pattern | What to do instead |
|---|---|
| Asserting on mock `verify { … }` call patterns | Use a fake and assert on the resulting state or emission. |
| MockK / Mockito / JUnit / `java.*` in `commonTest` | They don't compile or run for iOS. Use fakes, `kotlin.test`, and Kotlin/kotlinx types. |
| Running the suite only on Android | Run `iosSimulatorArm64Test` too — string, number-formatting, and concurrency behavior can differ on Kotlin/Native. |
| Waiting in real time (`Thread.sleep()`, a `delay()` outside `runTest`'s virtual time) to "let things finish" | Use `UnconfinedTestDispatcher`, Turbine, a gated fake, or `advanceTimeBy`. A `delay` the code under test makes inside `runTest` is virtual and fine. |
| Backticked test names with spaces in `commonTest` | `thing_doesSomething_whenCondition` ([Tools](#tools)) |
| Calling a test "done" after CI passed | CI runs only the Android host tests; run `allTests` on a Mac for iOS. |
| Two `@Test` methods sharing mutable state on the test class | Make state local to each test or reset in `@BeforeTest`. |
| Real `Dispatchers.IO` / `Default` reaching production code under test | Pass `TestAppDispatchers` (see [Dispatchers and time](#dispatchers-and-time)). |
| `Clock.System` or "now" read inside the test | Inject `TestClock` and move it explicitly. |
| Fake silently swallows exceptions and returns success | Fakes should mirror real failure modes; expose a settable result (`nextResult`) that takes any error case. |
| Testing private fields via reflection | Test through the public surface; if a behavior isn't observable, it shouldn't have a test. |
| Stopping the test suite at the happy path | Walk the [break-vector catalogue](#step-3--the-break-vector-catalogue) before declaring done; a mutation pass is an optional deeper check when requested. |
| Several tests that would all fail for the same one-line production change | Keep one; spend the others on angles from [Step 4 — Distinct angles only](#step-4--distinct-angles-only). |
| Only ASCII, only positive numbers, only mid-range values | Every text input gets a unicode/emoji case; every number gets its boundary and overflow case. |
| Writing tests straight from the implementation you just read | Enumerate break vectors from the *contract* first — reading the implementation makes you test what it does, not what it should do. |

---

## Checklist: a new unit test suite

- [ ] It touches no disk, network, database, real clock or real concurrency; otherwise it's an integration test ([What is a unit test (sharp definition)](#what-is-a-unit-test-sharp-definition)).
- [ ] Break vectors were listed from the contract before writing (Steps 1–5): unicode/emoji, boundaries and overflow, ordering and races; only distinct angles are kept.
- [ ] `commonTest` with `kotlin.test`, Kotest assertions and Turbine; no MockK, Mockito, JUnit or `java.*`; names like `thing_doesSomething_whenCondition` ([Tools](#tools)).
- [ ] Hand-written fakes (from `:feature:<name>:testing`) with a settable failure result (`nextResult`); assertions on state or emissions, never on calls ([Fakes, not mocks](#fakes-not-mocks)).
- [ ] `TestAppDispatchers`, `TestClock`, and `runViewModelTest` / `viewModel.test { }` for ViewModels; no real waits ([Dispatchers and time](#dispatchers-and-time)).
- [ ] A rule that holds for every input (a round trip, an order, a limit) has a `*PropertyTest` too, on generators that match the real input ([Property-based tests](#property-based-tests)).
- [ ] Effects collected with Turbine, the event sent inside `test { }` ([Testing effects](#testing-effects)).
- [ ] Green on the Android host **and** the iOS simulator (`allTests` on a Mac): CI runs only the host ([Where unit tests live and how they run](#where-unit-tests-live-and-how-they-run)).
- [ ] A new module is listed in `coverage/build.gradle.kts` (**kmp-kover-setup**).
