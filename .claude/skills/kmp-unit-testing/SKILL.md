---
name: kmp-unit-testing
description: |
  Unit testing for Kotlin Multiplatform (Android + iOS) - an adversarial "how would I break this?" methodology first, then kotlin.test in commonTest, Kotest assertions, Turbine, hand-written fakes (from feature testing modules), StandardTestDispatcher / UnconfinedTestDispatcher, SavedStateHandle, dispatcher injection, and an optional kotlin-mutation-testing pass (run only when explicitly requested). Every suite starts by enumerating break vectors - unicode and emoji input, numeric overflow, boundary conditions, ordering and state-machine races - and keeps only distinct, non-overlapping test angles. A unit test runs entirely in-process, in memory, with NO I/O - no disk, no network, no database, no real clock, no real concurrency. It can wire many real classes together as long as none of them cross those boundaries. Use this skill whenever writing or reviewing tests for ViewModels, validators, mappers, use cases, formatters, reducers, or any pure-logic unit. Trigger on phrases like "unit test", "test the ViewModel", "test this logic", "fake repository", "Turbine", "UnconfinedTestDispatcher", "StandardTestDispatcher", "runTest", "kotlin.test", "commonTest", "test the validator", "test the mapper", or "test the use case".
---

# KMP Unit Testing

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
- The collaborator throwing an exception instead of returning `Result.Failure`.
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
@Test
fun `malformed emails are rejected`() {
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

Which libraries are allowed is decided in `kmp-mobile-app-template` §Approved stack. This table shows how they are used for unit tests:

| Concern | Tool | Comes from |
|---|---|---|
| Test structure | `kotlin.test`: `@Test`, `@BeforeTest`, `@AfterTest`, `@Ignore` | `kmp.library` (every module's `commonTest`) |
| Assertions | **Kotest assertions**: `shouldBe`, `shouldContainExactly`, `shouldBeNull`, `withClue` | `kmp.library` |
| Flow / StateFlow | Turbine (`.test { awaitItem() }`) | `commonTest { implementation(projects.core.testing) }` |
| Coroutines | `kotlinx-coroutines-test`: `runTest`, `UnconfinedTestDispatcher`, `StandardTestDispatcher` | `core:testing` |
| Threads and time | `TestAppDispatchers(dispatcher)`, `TestClock(now)` | `core:testing` |
| Domain fakes and builders | `Fake<Noun>Repository`, `a<Model>(…)` | `:feature:<name>:testing` |

Everything is multiplatform and lives in `commonTest`. Nothing JVM-only: no `org.junit.*`, no JUnit 4 rules, no JUnit 5 annotations (`@BeforeEach`, `@AfterEach`, `@Nested`, `@ParameterizedTest`, `@DisplayName`), no MockK/Mockito, no `java.*`. Instead of `@ParameterizedTest`, write one table-driven test that loops over the inputs and wraps each assertion in `withClue` (§Step 4). Instead of `@Nested`, use one test class per behavior group.

## Where unit tests live and how they run

Unit tests live in **`commonTest`** of the module under test and run on both platforms from the same source:

| Run on | Command |
|---|---|
| Android (host JVM, no device) | `./gradlew :feature:articles:presentation:testAndroidHostTest` |
| iOS simulator | `./gradlew :feature:articles:presentation:iosSimulatorArm64Test` |
| Every target | `./gradlew :feature:articles:presentation:allTests` |

A unit test is done only when it passes on **both** Android and iOS. Host tests are enabled by the `kmp.library` convention plugin (`kmp-build-logic`). Backticked test names with spaces work on both the host JVM and iOS.

---

## ViewModel test setup

```kotlin
class ArticleListViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val repository = FakeArticleRepository()          // from :feature:articles:testing

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = ArticleListViewModel(
        observeFeed = ObserveArticleFeedUseCase(repository),     // real use cases: pure logic
        refreshArticles = RefreshArticlesUseCase(repository),
        loadMoreArticles = LoadMoreArticlesUseCase(repository),
    )
}
```

`UnconfinedTestDispatcher` runs coroutines eagerly, so you don't need `advanceUntilIdle()` after every event. Switch to `StandardTestDispatcher` when the test must observe an intermediate state, such as "loading" before the result arrives (example below). Classes that are not ViewModels receive test `AppDispatchers` (all pointing at the test dispatcher) from `core:testing`. `@Test`/`@BeforeTest`/`@AfterTest` come from `kotlin.test`, and `Dispatchers.setMain`/`resetMain` work on iOS too, so this setup runs unchanged on both platforms.

---

## Testing state with Turbine

```kotlin
@Test
fun `refresh failure with empty cache shows full-screen error`() = runTest {
    repository.nextResult = Result.Failure(ArticlesError.Data(DataError.Network.NO_INTERNET))
    val vm = viewModel()

    vm.state.test {
        val state = expectMostRecentItem()
        state.isRefreshing shouldBe false
        state.fullScreenError shouldBe DataError.Network.NO_INTERNET.toMessage()   // a UiText, compared by value
    }
}
```

### Intermediate states (loading before the result)

A fake that answers at once never shows "loading": the flag goes up and down before anyone looks, and `StateFlow` conflates the two emissions. Make the in-between state exist by **holding the command in the fake** with a `gate`, then release it (this is how `FakeArticleRepository` and `ArticleListViewModelTest` work):

```kotlin
@Test
fun whileTheFirstLoadRuns_theScreenShowsLoading() = runTest {
    repository.gate = CompletableDeferred()          // every command now suspends until completed
    val vm = viewModel()

    vm.state.value.isInitialLoading shouldBe true
    repository.articles.value = listOf(anArticle(id = 1))
    repository.gate?.complete(Unit)

    vm.state.value.isInitialLoading shouldBe false
    vm.state.value.articles.size shouldBe 1
}
```

The same gate tests guards ("a second `Refresh` while one runs is ignored": hold the first, send the second, assert `repository.calls`). Reach for `StandardTestDispatcher` + `runCurrent()`/`advanceUntilIdle()` only when the waiting happens inside the class under test (a `delay`, a debounce), not in a collaborator.

## Testing effects

```kotlin
@Test
fun `clicking an article opens it`() = runTest {
    val vm = viewModel()
    vm.effects.test {
        vm.onEvent(ArticleListUiEvent.ArticleClicked(42L))
        awaitItem() shouldBe ArticleListUiEffect.OpenArticle(42L)
    }
}
```

---

## Fakes, not mocks

Every repository, data source and service collaborator is replaced with a **hand-written fake**: a working in-memory implementation of the real interface. A feature's domain fakes and builders live in `:feature:<name>:testing`, and cross-cutting ones live in `:core:testing`, so many test modules can reuse them.

```kotlin
// :feature:articles:testing (abridged from the live FakeArticleRepository)
class FakeArticleRepository(initial: List<Article> = emptyList()) : ArticleRepository {
    val articles = MutableStateFlow(initial)                       // drive observers
    var nextResult: EmptyResult<ArticlesError> = Result.Success(Unit)  // make commands fail
    var gate: CompletableDeferred<Unit>? = null                    // hold commands (§Intermediate states)
    val calls = mutableListOf<String>()                            // what was asked, for guard tests

    override fun observeArticles(): Flow<List<Article>> = articles
    override suspend fun refresh() = command(REFRESH)
    // …

    private suspend fun command(name: String): EmptyResult<ArticlesError> {
        calls += name
        gate?.await()
        return nextResult
    }
}

fun anArticle(id: Long = 1, title: String = "Title", /* … */) = Article(id = id, title = title /* … */)
```

A fake mirrors the real failure modes (`nextResult` can be any `<Feature>Error`); it never swallows a failure and answers success.

Why fakes win:
- Tests check **behavior** (resulting state, emitted values), not call patterns.
- When the interface changes, the fake stops compiling, so tests can't silently drift from the real contract.
- One fake serves dozens of tests; mocks repeat their setup in every test.

**MockK and Mockito don't run on iOS**: they rely on JVM bytecode manipulation, which Kotlin/Native doesn't have, so a `commonTest` that uses them can't compile for iOS. They are not used anywhere, `androidHostTest` included. If a collaborator's type isn't yours (a platform or library class), **wrap it in an interface you own and fake that**: the wrapper is also what production code should depend on. **Mokkery** (KMP-compatible) is the last resort, only for a type you don't own and can't reasonably wrap.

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
| `androidMain`, needs Android framework | `androidDeviceTest` | `connectedAndroidDeviceTest` (device/emulator) |
| `androidMain`, plain JVM types only | `androidHostTest` | `testAndroidHostTest` |
| `iosMain` | `iosTest` | `iosSimulatorArm64Test` |

Don't force Android-framework code onto the JVM by adding shadows or Robolectric — run it on a device.

This is rare. Most genuine units are `commonMain` code tested from `commonTest`. When an `expect`/`actual` pair has logic in both actuals, test the shared contract once in `commonTest` so the same assertions run against both implementations.

---

## SavedStateHandle in tests

Construct it directly with a map. No mocking needed, and it works in `commonTest`:

```kotlin
val vm = EditProfileViewModel(SavedStateHandle(mapOf("name" to "Ada")), /* fakes */)
vm.state.value.name shouldBe "Ada"
```

This is also how to test **restoration after process death**: put the values the ViewModel saved into the handle, build a new ViewModel with it, and assert the restored state. Test the other direction too: send `NameChanged("Bo")` and assert `savedState.get<String>("name") shouldBe "Bo"`. The test runs on iOS as well, even though only Android restores the handle at runtime (`kmp-presentation-mvi` §Process death).

---

## Dispatchers and time

Production code never references `Dispatchers.*` or `Clock.System` (`kmp-mobile-app-template` golden rule 7). Tests therefore pass:
- the test `AppDispatchers` from `core:testing` to classes that switch threads;
- a fixed or advanceable fake `Clock` to anything that reads the time (cache TTLs, "updated 5 min ago").

ViewModels only need `Dispatchers.setMain(...)`.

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

If a mutation survives because the production behavior it changes is not observable through the public API, the answer is usually that the unit needs a new public observation point — not that the test should be loosened.

---

## Anti-patterns

| Anti-pattern | What to do instead |
|---|---|
| Asserting on mock `verify { … }` call patterns | Use a fake and assert on the resulting state or emission. |
| MockK / Mockito / JUnit / `java.*` in `commonTest` | They don't compile or run for iOS. Use fakes, `kotlin.test`, and Kotlin/kotlinx types. |
| Running the suite only on Android | Run `iosSimulatorArm64Test` too — string, number-formatting, and concurrency behavior can differ on Kotlin/Native. |
| `delay()` or `Thread.sleep()` in tests | Use `UnconfinedTestDispatcher` and Turbine. |
| Two `@Test` methods sharing mutable state on the test class | Make state local to each test or reset in `@BeforeTest`. |
| Real `Dispatchers.IO` / `Default` reaching production code under test | Pass test `AppDispatchers` (see [Dispatchers and time](#dispatchers-and-time)). |
| Fake silently swallows exceptions and returns success | Fakes should mirror real failure modes; expose a settable result (`nextResult`) that takes any error case. |
| Testing private fields via reflection | Test through the public surface; if a behavior isn't observable, it shouldn't have a test. |
| Stopping the test suite at the happy path | Walk the [break-vector catalogue](#step-3--the-break-vector-catalogue) before declaring done; a mutation pass is an optional deeper check when requested. |
| Several tests that would all fail for the same one-line production change | Keep one; spend the others on angles from [Step 4 — Distinct angles only](#step-4--distinct-angles-only). |
| Only ASCII, only positive numbers, only mid-range values | Every text input gets a unicode/emoji case; every number gets its boundary and overflow case. |
| Writing tests straight from the implementation you just read | Enumerate break vectors from the *contract* first — reading the implementation makes you test what it does, not what it should do. |
