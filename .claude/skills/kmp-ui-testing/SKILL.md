---
name: kmp-ui-testing
description: |
  Compose Multiplatform UI testing for this KMP (Android + iOS) project - shared commonTest tests with the v2 runComposeUiTest, run on the iOS simulator and as Android device tests (no Robolectric, no host-JVM Compose). Covers stateless Screen tests per state, UI + real ViewModel tests, full-app E2E tests on the real Koin graph with only the device boundary replaced, the Robot pattern, the compose.ui.test plugin and the *UiTest host filter, and v2 synchronization (waitForIdle, waitUntil, mainClock.autoAdvance). Use it when writing or reviewing tests that drive Compose UI on a device, emulator or simulator. Trigger on "UI test", "Compose test", "runComposeUiTest", "UiTest", "test the screen", "E2E test", "Robot pattern", "test the navigation flow", "instrumented UI test", "device test", "connectedAndroidDeviceTest", "mainClock", "waitForIdle", or "test the LaunchedEffect".
---

# KMP UI Testing

> For pure logic and ViewModel tests, see **kmp-unit-testing**; for multi-layer tests without UI (repository + Room + `MockEngine`), **kmp-integration-testing**; for how screens, Entries and effects are built, **kmp-presentation-mvi**; for the plugins, **kmp-build-logic**.

Rules in this skill carry a level, so you know which ones are negotiable:

| Tag | Meaning |
|---|---|
| **[Compose]** | Behavior of the Compose UI test framework: true in any Compose project |
| **[KMP]** | What changes because the test must compile and run on Android **and** iOS |
| **[Project]** | A mandatory rule of this project, often wired into the build (convention plugins, host filter) |

How to read its examples:
- **`(live code)`** marks tests that exist in the `core:*` modules or `:composeApp` (`ButtonsUiTest` and the other design-system `*UiTest`s, `AppUiTest`), which every project keeps.
- **`feature/articles`** examples (`ArticleListUiTest`, `ArticleDetailUiTest`, `FakeArticleRepository`) come from the reference feature. A project builds its first feature from it, then deletes it; the examples stay valid as the shape to copy. The patterns hold for every feature; the names are the reference feature's.
- Every other name (`LoginScreen`, `LoginViewModel`, `FakeAuthRepository`, `Res.string.login_*`, …) is **illustrative**.

Versions in use when this skill was last checked: Compose Multiplatform 1.12.2 (its Android test runtime is androidx Compose UI test 1.12.1), Espresso 3.7.0, AndroidX test runner 1.7.0. Your project's `gradle/libs.versions.toml` is authoritative; never trust a version number from this text.

---

## Principles

- **[Project] Device and simulator only:** shared `commonTest` tests with `runComposeUiTest`, no Robolectric, no host-JVM Compose ([Device and simulator only](#device-and-simulator-only--no-robolectric-no-host-jvm-compose)).
- **[Compose] Find nodes the way users do:** text, then content description, then a test tag ([Selecting nodes](#selecting-nodes--text--content-description--test-tag)).
- **[Project] Stateless Screens are tested per meaningful state;** the real ViewModel and the full app (E2E) only where the wiring is the behavior ([Stateless screen](#stateless-screen-one-test-per-meaningful-state), [E2E](#e2e)).
- **[Compose] Synchronize with the v2 rules,** never with sleeps ([Synchronization](#synchronization--the-v2-dispatcher-rules)).

---

## What is a UI test (sharp definition)

A UI test:

- Exercises Compose Multiplatform UI on a **real device, emulator, or iOS simulator** via `runComposeUiTest { }`, written once in `commonTest` (one exception: an E2E that needs the Android `Context`, [E2E](#e2e)).
- Tests **behavior**, not the existence of components.
- Comes in three flavors:
  - **Stateless Screen**: the `<Screen>Screen` rendered with a hand-built `UiState`; the test checks what is shown and which `UiEvent`s are sent. The most common kind ([Stateless screen](#stateless-screen-one-test-per-meaningful-state)).
  - **UI + real ViewModel**: UI-layer integration. The screen is wired to its real ViewModel and real use cases; the repository is a fake ([UI + real ViewModel](#ui--real-viewmodel)).
  - **E2E**: the whole app on the real Koin graph, with only the device boundary replaced (a fake repository, or `MockEngine` + in-memory Room). Drives a complete user flow ([E2E](#e2e)).

### When to switch to a different skill

- Pure logic test with no Compose UI involved → use **kmp-unit-testing**.
- Multi-layer test that doesn't render UI (e.g., repository + Room + MockEngine) → use **kmp-integration-testing**.

---

## Tools

Which libraries are allowed is decided in `kmp-project-conventions` [Approved stack](../kmp-project-conventions/SKILL.md#7-approved-stack). This table only shows how they are used for UI tests.

| Concern | Library |
|---|---|
| Test framework | `kotlin.test` (`@Test`, `@BeforeTest`, `@AfterTest`): no JUnit4 rules in shared tests |
| Compose UI test | `org.jetbrains.compose.ui:ui-test` in `commonTest` |
| Test entry point | `androidx.compose.ui.test.v2.runComposeUiTest { }` (`@OptIn(ExperimentalTestApi::class)`; the v1 `androidx.compose.ui.test.runComposeUiTest` is deprecated): replaces `createAndroidComposeRule`. Its block is `suspend`. |
| Assertions | Compose semantics assertions (`assertIsDisplayed`, `assertIsNotEnabled`, `assertIsOn`, `assertCountEquals`, …); Kotest assertions (`shouldBe`) for non-UI values such as captured events |
| Fakes and builders | `Fake<Noun>Repository`, `a<Model>(…)` from `:feature:<name>:testing` (**kmp-unit-testing** [Fakes, not mocks](../kmp-unit-testing/SKILL.md#fakes-not-mocks)) |
| Network boundary (E2E) | Ktor `MockEngine` (from `core:testing`), bound in place of the app's `HttpClientEngine` |
| Storage boundary (E2E) | In-memory Room: `inMemoryDatabaseBuilder<AppDatabase>().buildDatabase(…)` from `core:testing` |
| Runner | iOS simulator (`iosSimulatorArm64Test`) + Android device test (`connectedAndroidDeviceTest`, `AndroidJUnitRunner`) |

**[Project] Setup is one plugin: `convention.compose.ui.test`** (`kmp-build-logic`). `cmp.feature` applies it, so every feature `presentation` module has it; `:composeApp` and `core:designsystem` apply it explicitly. Any other module with UI tests adds it after `cmp.library` / `cmp.application`. It:
- applies `convention.android.device.test`: device tests with `sourceSetTreeName = "test"`, so `commonTest` is compiled into them, plus `AndroidJUnitRunner`;
- adds `ui-test` to `commonTest`;
- adds to `androidDeviceTest`: `ui-test-junit4-android`, `ui-test-manifest` (declares the `ComponentActivity` that `runComposeUiTest` launches on Android) and Espresso 3.7 (the Espresso 3.5 that `ui-test-junit4` brings crashes on API 36: `InputManager.getInstance` is gone).

iOS needs no extra setup. Test-only modules (`core:testing`, `:feature:<name>:testing`) go in `commonTest.dependencies` as usual.

---

## Device and simulator only — no Robolectric, no host-JVM Compose

UI tests live in `commonTest` (except the Android half of a deeper E2E, [E2E](#e2e)) and run **on a real Android device/emulator and on the iOS simulator**. Two things are explicitly off the table:

- **Robolectric**: simulates the framework just well enough to mislead. Off-device behavior diverges from on-device behavior in subtle ways that matter for UI.
- **Running UI tests on the host JVM** (`testAndroidHostTest`, or a desktop JVM target): runs the Compose runtime with no real Android or iOS. Skips real layout, real input dispatch, and real lifecycle. Don't use it.

Always:

```kotlin
// imports: androidx.compose.ui.test.ExperimentalTestApi, androidx.compose.ui.test.v2.runComposeUiTest, kotlin.test.Test
@OptIn(ExperimentalTestApi::class)
class LoginScreenUiTest {

    @Test
    fun someBehavior() = runComposeUiTest {
        setContent { AppTheme(dynamicColor = false) { /* screen under test */ } }
        // onNodeWithText(...), mainClock, waitForIdle() are available on `this`
    }
}
```

- **[Project]** Wrap the content in `AppTheme(dynamicColor = false)`: the real theme, with fixed colors instead of the device's wallpaper-based ones (every live `*UiTest` does this). `App()` already applies the theme.
- **[KMP]** `createAndroidComposeRule` / `createComposeRule` and `@get:Rule` are JUnit4/Android-only and do not exist in `commonTest`.

### Keeping UI tests off the host JVM

`commonTest` is also compiled into the Android host test run. **[Project]** To stop UI tests from executing there:

- **Name every UI test class `*UiTest`.** The base `kmp.library` plugin filters every host `Test` task with `AndroidTesting.HOST_EXCLUDED_TEST_PATTERNS` (`"*UiTest"`, `"*IntegrationTest"`; `build-logic/.../model/GradleNames.kt`, applied in `KotlinMultiplatform.kt`). `Test` tasks are only the JVM host tests, so Android device tests and iOS tests are unaffected.
- **Test method names must not contain spaces.** Backticked names fail on Android devices; use `thing_doesSomething_whenCondition` (as in **kmp-unit-testing**).

| Run on | Command |
|---|---|
| iOS simulator (macOS only) | `./gradlew :feature:articles:presentation:iosSimulatorArm64Test` |
| Android device/emulator | `./gradlew :feature:articles:presentation:connectedAndroidDeviceTest` |
| One class on a device | `./gradlew :feature:articles:presentation:connectedAndroidDeviceTest "-Pandroid.testInstrumentationRunnerArguments.tests_regex=.*ArticleListUiTest.*"` (device tests reject Gradle's `--tests`; `…class=<fully.qualified.ClassName>` also works) |
| Design-system / whole app | `:core:designsystem:…`, `:composeApp:…` with the same tasks |

A UI test is done when it is green on **both**.

**[Project] Who runs what.** Neither CI's `ci` job (`.github/workflows/ci.yml`: `./gradlew check` and the debug build) nor the pre-push `./gradlew check` runs device tests: they need an attached emulator/device. The `Android device` workflow (`.github/workflows/android-device.yml`: an x86_64 emulator on a Linux runner; nightly, by hand, PRs labelled `android-device`; a PR runs on Android 14, nightly and manual runs also on `minSdk` and `targetSdk`, which `AndroidVersionsTest` in `:architecture-test` keeps in step with the version catalog) runs `connectedAndroidDeviceTest`; locally, run it with an emulator started. Label a PR `android-device` when it changes a UI or device test. The iOS simulator run is the `iOS` workflow (`.github/workflows/ios.yml`: nightly, by hand, PRs labelled `ios`) or `iosSimulatorArm64Test` on a Mac. On a PR, both workflows test only the modules the change can break (**kmp-build-logic**, "Affected modules"). Kover measures only the host tests, so UI tests don't count toward the coverage floor; logic that only a UI test covers needs a unit test too. A test that needs something Android 8 or its emulator doesn't have (a web view new enough for a bridge) says so with `@SdkSuppress` and a KDoc, and what the app does there instead has its own test.

---

## Accessibility checks — first line of every test

**[Project]** Every `runComposeUiTest { }` starts with `enablePlatformAccessibilityChecks()` (`core:testing`, `ui/`). On Android it turns on Google's Accessibility Test Framework (`androidx.compose.ui:ui-test-accessibility`, [ADR 0007](../../../docs/adr/0007-android-test-libraries-in-test-code.md)). From then on, every `perform*` call checks the whole screen: touch targets of at least 48 dp, missing labels, text contrast. The test fails on an error. Compose on iOS has no such checker, so the call does nothing there, and VoiceOver stays a manual check before a release. `CodingRulesTest.uiTests_turnOnTheAccessibilityChecks_inEveryTest` fails when a `*UiTest` leaves it out.

- **[Compose]** The checks run only on interactions. A state test that only asserts what is displayed checks nothing. Its screen still gets checked through the tests that click on it.
- **[Compose]** The check lets a frame pass before each `perform*` (seen on the emulator). Input that must land in one frame (`mainClock.autoAdvance = false`, live: `AppUiTest.twoRowsTappedInOneFrame_openOneDetailScreen`) goes inside `withoutPlatformAccessibilityChecks { }`, with a comment saying why. The checks are back on right after the block.
- **[Project]** The navigator ignores a push within 300 ms of the last screen being shown, on the real clock (**kmp-navigation**). A test that opens a screen and right away taps something on it that opens the next one calls `waitPastTheDoubleTapGuard()` (`core:testing`, `ui/`) before that tap, as a person would wait; a fast simulator otherwise taps inside the window and the next screen never opens (live: `AppUiTest.thePickedCountry_comesBackToTheForm_andFillsItsField`). Back is never held back, so it needs no wait.
- **[Project]** Don't switch the checks off for a failing component. Fix the component (`kmp-compose-components`, Accessibility). If the framework is wrong, write a test-specific suppression with a comment that says why.

## Users' settings

**[Project]** Every screen and component is drawn with large text (twice the size), in the dark theme, right to left and in a 320 dp wide window. `checkInEveryUserSetting` (`core:testing`) takes a screen's previews, so a state is written once:

```kotlin
@Test
fun everyState_worksWithTheUsersSettings() = runComposeUiTest {
    enablePlatformAccessibilityChecks()
    checkInEveryUserSetting {
        sample("content") { OrdersHomeContentPreview() }
        sample("empty") { OrdersHomeEmptyPreview() }
    }
}
```

- It fails with the name of every control that is cut off, whose label is cut off, or that no scrolling reaches. On Android it also runs the accessibility checks in each setting, which find a dark theme with too little contrast.
- It also fails for every text (a control's or not) with a word broken in two ("Searc", "h") or lines cut off by a place that is too low. Text inside `clearAndSetSemantics` can't be found: look at its preview with `fontScale = 2f`.
- It lists every problem at once. The usual fixes: let the screen scroll, let a row wrap (`FlowRow`), use `heightIn(min = …)` instead of `height(…)`, and give a label room instead of `maxLines = 1`.
- Previews are `internal`, not `private`, so the test can use them. The generators write the test, and Konsist (`ScreenStateTest`) fails when a preview is in no test. Pass `scrolls = true` for a component's previews, which may be higher than a screen.
- Another window on top (a dialog, a menu) keeps the device's own text size: check those by hand.

## Synchronization — the v2 dispatcher rules

This is the most common reason a UI test hangs, flakes, or passes for the wrong reason. Read it before writing any test that touches `LaunchedEffect`, `produceState`, `rememberCoroutineScope`, animations, or a ViewModel.

### What `runComposeUiTest` v2 does

**[Compose]** The v2 API (`androidx.compose.ui.test.v2`, the one this project uses) runs composition coroutines on a **`StandardTestDispatcher`**: a coroutine launched from composition (`LaunchedEffect`, `produceState`, `rememberCoroutineScope().launch`) is queued and runs when the test **waits for idle**. The deprecated v1 API used `UnconfinedTestDispatcher`, which ran them eagerly; tests written for v1 can break after moving to v2.

You rarely call anything yourself, because the test waits for idle on its own:

- **Every finder and assertion** (`onNodeWithText(…)`, `.assertIsDisplayed()`, `.performClick()`, …) first waits until Compose is idle: pending recompositions, queued composition coroutines, and, with `mainClock.autoAdvance = true` (**the default**), animations and `delay`s in composition, by advancing the virtual clock.
- So `performClick()` followed by `onNodeWithText(…).assertIsDisplayed()` needs no manual synchronization: the assertion waits.

You must synchronize yourself in three cases:

| Case | What to do |
|---|---|
| Asserting a **non-UI value** (captured events, a fake's `calls`, a counter) after something that runs in a composition coroutine | `waitForIdle()` first: no finder ran, so nothing waited (live: `aShortList_asksForMore`, where a `LaunchedEffect` sends `LoadMore`) |
| An **endless animation** (shimmer, indeterminate progress) on screen | `mainClock.autoAdvance = false` **before** `setContent`, otherwise waiting for idle never ends (live: `theFirstLoad_showsPlaceholders`) |
| Asserting **at a point in time** (mid-animation, before a `delay` in composition finishes, a debounce) | `mainClock.autoAdvance = false`, then `mainClock.advanceTimeBy(ms)` exactly as far as the behavior needs |

```kotlin
// feature/articles — ArticleListUiTest (live code)
@Test
fun aShortList_asksForMore() = runComposeUiTest {
    enablePlatformAccessibilityChecks()
    val events = mutableListOf<ArticleListUiEvent>()
    setContent {
        AppTheme(dynamicColor = false) {
            ArticleListScreen(
                ArticleListUiState(articles = PagingState(items = LoadState.Content(listOf(article(1))))),
                onEvent = { events += it },
            )
        }
    }

    waitForIdle()

    events shouldBe listOf(ArticleListUiEvent.LoadMore)
}

@Test
fun theFirstLoad_showsPlaceholders() = runComposeUiTest {
    mainClock.autoAdvance = false // the shimmer animates forever
    setContent { AppTheme(dynamicColor = false) { ArticleListScreen(ArticleListUiState(articles = PagingState(isRefreshing = true)), onEvent = {}) } }

    onNodeWithContentDescription("Loading").assertIsDisplayed()
}
```

**[Compose] Work outside Compose's clock.** A ViewModel's `viewModelScope` runs on the real `Dispatchers.Main.immediate`, and data-layer work runs on the real `AppDispatchers`. Compose's idling does not track coroutines running on other threads, and how it treats work queued on the real main thread differs between Android and iOS. When the screen waits for such work, wait for its **visible result** with `waitUntil(timeoutMillis = …) { onAllNodesWithText(…).fetchSemanticsNodes().isNotEmpty() }` (or `waitUntilExactlyOneExists(hasText(…))`), never with a fixed `advanceTimeBy(2_000)`: the virtual clock doesn't move real threads. A fake that answers at once (`FakeArticleRepository`) avoids most of this.

### Older projects (v1 API, Compose < 1.11)

Compose Multiplatform below 1.11 and the deprecated v1 `runComposeUiTest` use `UnconfinedTestDispatcher`: composition coroutines run eagerly, and `waitForIdle()` is rarely needed. A project created from this project starts on v2; when you read older examples, assume they under-synchronize.

---

## What to test (and what NOT to test)

**Don't:**

- Write a UI test for every stateless component in isolation. If the component takes state and emits actions, snapshot-testing every visual variant adds noise without catching regressions. Stateless components belong to previews, not tests. **[Project]** Exception: the design-system components, whose *behavior* (clicks, enabled, checked, semantics) is tested once in `core:designsystem` (`ButtonsUiTest` and its siblings), so features don't re-test it.
- Re-test logic that lives in the ViewModel (state transitions, error mapping). That's `kmp-unit-testing` territory.

**Do:**

- Test **screen behavior**: each state the screen can be in, and the events its controls send; with the real ViewModel where the wiring itself is the risk.
- Test **E2E**: a full happy path through navigation + at least one realistic failure path (network error, validation rejection).

---

## How to enumerate UI test cases

Same discipline as **kmp-unit-testing** [Core methodology](../kmp-unit-testing/SKILL.md#core-methodology--test-as-someone-who-wants-to-break-the-code). For every screen or flow ask:

> **"How could this user flow break?"**

Default checklist:

- Empty state, loading state, error state, retry path.
- Network failure mid-flow.
- Rapid double-clicks (debouncing / disabled state on submit buttons).
- Back navigation mid-flow.
- Configuration change (rotation) preserves state: Android-only behavior; cover it in an Android-only test in `androidDeviceTest` when it matters.
- Process death: the back stack and the ViewModels rebuilt from the route are covered once by `ProcessDeathUiTest` in `core:navigation`'s `androidDeviceTest` (`StateRestorationTester` with a fresh `ViewModelStoreOwner`). It is Android only: process death is an Android lifecycle, and Compose on iOS has no `StateRestorationTester`. Restoring from `SavedStateHandle` is Android-only at runtime, so that logic is unit-tested in `commonTest` (**kmp-unit-testing** [SavedStateHandle in tests](../kmp-unit-testing/SKILL.md#savedstatehandle-in-tests)).
- iOS-specific: content is not hidden behind the notch / home indicator (safe area insets), and every non-root screen has a visible back button.
- Accessibility (every interactive node has `contentDescription` or visible text).
- RTL layout, but only when the screen has directional layout that matters.
- Long content (overflow, scroll, truncation).

Stop when the next failure mode you can name would re-test something already covered.

---

## Selecting nodes — text > content description > test tag

Always select UI nodes in this priority order:

1. **`onNodeWithText(...)`**: for any node that displays user-visible text (buttons, labels, error messages).
2. **`onNodeWithContentDescription(...)`**: for nodes without visible text but with an accessibility label (icon buttons, image-only nodes, fields whose label sits in `Modifier.semantics { contentDescription = ... }`).
3. **`onNodeWithTag(...)`**: **last resort**, only when neither text nor content description can target the node uniquely. Adding a `Modifier.testTag(...)` to production code purely for tests is acceptable but should be rare; if you reach for it, briefly justify why text/contentDescription wouldn't work.

Why this order: text and content description are real product attributes: they ship to users and accessibility services. Tests using them double as accessibility checks and stay correct as long as the UX stays correct. Test tags are private to the test, easy to forget to update, and offer no user-facing benefit.

**[Compose]** Useful variants:
- Several matching nodes: `onAllNodesWithText(…).assertCountEquals(n)`; `onNodeWithText` fails when more than one node matches.
- Text inside a node that merges its children's semantics (a clickable card, a list item): pass `useUnmergedTree = true` to reach the child (live: `articles_areListed_andAClickOpensOne` matches each card's `"NASA · 3 Dec 2026"` line this way).

### Use string resources, never hardcoded text

If the displayed text comes from `stringResource(Res.string.…)` in production, the **test must read the same resource**, not duplicate the literal. There is no `activity.getString(...)` in shared tests: resolve Compose Multiplatform resources with the suspending `getString` (`org.jetbrains.compose.resources.getString`; `getString(res, arg1, …)` for formatted strings). The `runComposeUiTest` block is `suspend`, so call it directly, as `ArticleListUiTest` does. A Robot in the screen's own module makes its string-reading methods `suspend fun` for the same reason ([Robot pattern](#robot-pattern-e2e-only)). Don't add a non-suspend `runBlocking { getString(…) }` helper: it blocks the thread the Compose test runs on, and nothing needs it.

```kotlin
// ❌ Bad — string drifts on translation/copy edits.
onNodeWithText("Sign in").performClick()

// ✅ Good — single source of truth.
onNodeWithText(getString(Res.string.login_sign_in)).performClick()
```

`Res` is the module's generated resource class (`<package>.generated.resources.Res`); it is `internal`, so the test must live in the same module as the screen. `getString` resolves against the test device's locale.

The same rule applies to `onNodeWithContentDescription(...)`: read the resource, don't hardcode.

**Text the test supplies itself is a literal.** A label passed in by the test (`PillButton(text = "Save")` in `ButtonsUiTest`), a `UiText.Dynamic("No internet connection")` in a hand-built state, or a fake's article title is test data, not an app string; match it with the same literal.

### Decision flow

| Production code shows… | Use |
|---|---|
| Visible text from a string resource | `onNodeWithText(getString(Res.string.x))` |
| Text the test passed in (state, parameters, fake data) | The same literal: `onNodeWithText("Article 2")` |
| Visible text hardcoded inline | `onNodeWithText("…")` (and consider extracting to a string resource) |
| No text, but a `contentDescription` | `onNodeWithContentDescription(getString(Res.string.x))` |
| Neither, and the node is genuinely unidentifiable | Add `Modifier.testTag("login_email_field")` in production, select with `onNodeWithTag(...)` |

---

## Stateless screen (one test per meaningful state)

Every `<Screen>Screen` is stateless (`kmp-presentation-mvi`). Render it with a hand-built `UiState` and capture the events it sends:

```kotlin
// feature/articles — ArticleListUiTest (live code, abridged)
@OptIn(ExperimentalTestApi::class)
class ArticleListUiTest {
    // …
    @Test
    fun anError_fillsTheScreen_andRetryRefreshes() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        val events = mutableListOf<ArticleListUiEvent>()
        setContent {
            AppTheme(dynamicColor = false) {
                ArticleListScreen(ArticleListUiState(articles = PagingState(items = LoadState.Error(UiText.Dynamic("No internet connection")))), onEvent = { events += it })
            }
        }

        onNodeWithText("No internet connection").assertIsDisplayed()
        onNodeWithText(getString(Res.string.articles_list_retry)).performClick()

        events shouldBe listOf(ArticleListUiEvent.Refresh)
    }
    // …
}
```

The error is a `UiText.Dynamic` because the shared `error_*` strings belong to `core:presentation`, whose `Res` is `internal` to it. Which message a `DataError` maps to is the mapper's job, already covered by its own test; the screen test only checks that whatever message is in state is shown. `events` is asserted right after `performClick()` because the click handler sends the event synchronously; an event sent from a `LaunchedEffect` needs `waitForIdle()` first ([Synchronization](#synchronization--the-v2-dispatcher-rules)).

These replace screenshot tests (no screenshot tool is adopted: Robolectric-based ones are forbidden, and Google's layoutlib plugin doesn't support KMP library modules yet; ROADMAP, "Decisions and not adopted"): one test per state the screen can be in. The live suite has content + click (`articles_areListed_andAClickOpensOne`), loading (`theFirstLoad_showsPlaceholders`), error + retry, empty (`nothingToShow_saysSo`) and paging (`aShortList_asksForMore`). The Screen is `internal`, so its test lives in the same module.

---

## UI + real ViewModel

Use it when the wiring between screen and ViewModel is the risk (inputs feeding state, a ViewModel-driven message showing up), not for every screen. Build the ViewModel by hand with real use cases and a fake repository (no Koin), and render the **Screen** with the ViewModel's state, the way the Entry does. The Entry itself takes a `Navigator` and gets its ViewModel from `koinViewModel()`, so it belongs to E2E tests.

```kotlin
// Illustrative
@OptIn(ExperimentalTestApi::class)
class LoginScreenUiTest {

    private val fakeAuthRepository = FakeAuthRepository()                   // from :feature:auth:testing

    private fun viewModel() = LoginViewModel(
        signIn = SignInUseCase(fakeAuthRepository),   // real use case, fake repository
        savedState = SavedStateHandle(),
    )

    @Test
    fun submittingValidCredentials_signsIn() = runComposeUiTest {
        val viewModel = viewModel()
        setContent {
            val state by viewModel.state.collectAsState()
            AppTheme(dynamicColor = false) { LoginScreen(state = state, onEvent = viewModel::onEvent) }
        }

        // Email field uses Modifier.semantics { contentDescription = … } in production.
        onNodeWithContentDescription(getString(Res.string.login_email_label))
            .performTextInput("user@pl.com")
        onNodeWithContentDescription(getString(Res.string.login_password_label))
            .performTextInput("correctHorseBatteryStaple")
        onNodeWithText(getString(Res.string.login_sign_in)).performClick()

        waitForIdle()   // a non-UI assertion follows
        fakeAuthRepository.calls shouldBe listOf(FakeAuthRepository.SIGN_IN)   // navigation itself is an effect, covered in the ViewModel unit test
    }

    @Test
    fun submittingWrongPassword_showsErrorMessage() = runComposeUiTest {
        fakeAuthRepository.nextResult = Result.Failure(AuthError.WrongPassword)
        val viewModel = viewModel()
        setContent {
            val state by viewModel.state.collectAsState()
            AppTheme(dynamicColor = false) { LoginScreen(state = state, onEvent = viewModel::onEvent) }
        }

        onNodeWithText(getString(Res.string.login_sign_in)).performClick()

        onNodeWithText(getString(Res.string.login_error_wrong_password)).assertIsDisplayed()   // the finder waits
    }
}
```

- The ViewModel and use cases are real, the repository is a fake from `:feature:<name>:testing`, and the screen is exercised through real input dispatch: the identical test runs on an Android device and on the iOS simulator.
- `collectAsState()` is enough in the test host. The Entry uses `collectAsStateWithLifecycle` (JetBrains `lifecycle-runtime-compose`, added by `cmp.feature`), but lifecycle-aware collection is the Entry's concern, not what this test checks.
- The ViewModel runs on the real `Dispatchers.Main.immediate`; a fake that answers at once keeps the test inside Compose's idling. With a gated or slow fake, wait for the visible result with `waitUntil` ([Synchronization](#synchronization--the-v2-dispatcher-rules)).
- One-off effects (`UiEffect`) are collected by the Entry's `ObserveEffects`, which this test doesn't render; test them in the ViewModel unit test (**kmp-unit-testing** [Testing effects](../kmp-unit-testing/SKILL.md#testing-effects)) or through E2E.

---

## E2E

**[Project]** An E2E test runs the **whole app on the real Koin graph** and replaces only the device boundary, with `loadKoinModules`. It sets the content with `setShellContent` (`:composeApp` commonTest), not `setContent`: `AppShell` draws nothing until the `LaunchGate` opens (ADR 0023), and the preloaded files it waits for are read off the test's clock, so idling alone doesn't wait for them. The app's preferences stores stay real, on files in a fresh `testAppDirectories()` (`core:testing`) that `startAppTestKoin` binds in place of the app's directory. This is this project's `AppUiTest`:

```kotlin
// composeApp — AppUiTest (live code)
@OptIn(ExperimentalTestApi::class)
class AppUiTest {
    private val repository = FakeArticleRepository(
        listOf(anArticle(id = 1, title = "Starship clears its 12th flight"), anArticle(id = 2, title = "Europa Clipper sends first images")),
    )

    @BeforeTest
    fun startKoin() {
        startAppTestKoin(fakeRepositoriesModule(repository, FakeProfileRepository()))
    }

    @AfterTest
    fun tearDown() = stopKoin()

    @Test
    fun app_startsOnTheArticleList_andOpensAnArticle() = runComposeUiTest {
        setShellContent { App() }

        onNodeWithText("Starship clears its 12th flight").assertIsDisplayed().performClick()

        // The detail shows the article's summary, which the list doesn't.
        onNodeWithText("Summary of article 1").assertIsDisplayed()
    }
}

private fun fakeRepositoriesModule(articles: ArticleRepository, profiles: ProfileRepository) = module {
    single<ArticleRepository> { articles }
    single<ProfileRepository> { profiles }
}

// composeApp — AppTestKoin.kt (live code)
internal fun startAppTestKoin(vararg overrides: Module) {
    startKoinGraph(testEnvironment)
    loadKoinModules(listOf(deviceBoundaryModule) + overrides)
}
```

- `startAppTestKoin(…)` calls `startKoinGraph(testEnvironment)` (the build's env values for the app tests, ADR 0024), the graph the apps start in `initKoin(…)` without the background work (which leaves the process: **kmp-background-work**), then loads the device-boundary fakes every app test needs (`AppInfo`, the settings repository behind the `AppearanceSource`) and the test's own overrides, so the test exercises the real DI graph, navigation, Entries, ViewModels and theme.
- **[Project]** A `commonTest` can't call `androidContext(…)` (Android-only), so on Android this graph has **no `Context`**. Every binding that needs one (the file-based `AppDatabase`, DataStore, `SecureStore`, `AppInfo` and the `DeviceInfo` header behind `HttpClient`, …) fails as soon as something resolves it. That is why `AppUiTest` replaces the **repositories** (articles and registration; settings is in `startAppTestKoin`, whose DataStore files need the `Context`): nothing below them is ever built, and nothing leaves the device. A new feature whose screens `App()` can reach adds its fake here.
- A module loaded after `startKoinGraph(…)` **overrides** the app's binding of the same type. `stopKoin()` in `@AfterTest` is mandatory: the next test starts Koin again.
- The shell itself (theme, message host, navigation, deep links) has its own E2E test on the fake feature from `core:testing`, `AppShellUiTest`, which keeps running when the samples are removed (**kmp-navigation** [Testing the shell](../kmp-navigation/SKILL.md#testing-the-shell-the-fake-feature)).
- E2E tests live in `:composeApp`, because only it sees every feature and `App()`. Its `commonTest` already depends on `core:testing` and the features' `:testing` modules.

**Deeper E2E: real repository, fake network and storage.** To cover the data layer too, replace the boundary bindings instead of the repository: the `HttpClientEngine` with a `MockEngine` (the app's `HttpClient`, with its plugins, headers and JSON, stays real) and `AppDatabase` with an in-memory one. The real network stack needs the Android `Context` (see above), so on Android this test lives in **`composeApp/src/androidDeviceTest`** and starts Koin the way the app does, as the live `KoinGraphTest` there does. On iOS no `Context` is involved, so the same body should work in `iosTest` with `initKoin(testEnvironment)` (not yet run: needs a Mac).

```kotlin
// composeApp/src/androidDeviceTest: verified on the Android emulator (list from MockEngine → in-memory Room → detail)
@BeforeTest
fun setUp() {
    initKoin { androidContext(InstrumentationRegistry.getInstrumentation().targetContext) }
    loadKoinModules(
        module {
            single<HttpClientEngine> {
                MockEngine { request ->
                    when {
                        request.url.encodedPath.endsWith("v4/articles/") -> respond(ARTICLES_JSON, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
                        else -> respond("", HttpStatusCode.NotFound)
                    }
                }
            }
            single<AppDatabase> { inMemoryDatabaseBuilder<AppDatabase>().buildDatabase(get()) }   // core:testing; get() = AppDispatchers
        },
    )
}

@AfterTest
fun tearDown() = stopKoin()

@Test
fun app_loadsFromTheNetwork_andOpensTheArticle() = runComposeUiTest {
    setContent { App() }
    waitUntil(timeoutMillis = 10_000) { onAllNodesWithText("Mocked launch").fetchSemanticsNodes().isNotEmpty() }
    onNodeWithText("Mocked launch").performClick()
    onNodeWithText("Mocked summary").assertIsDisplayed()
}
```

`ARTICLES_JSON` is a response body in the API's shape (`{"next":null,"results":[{"id":7,"title":"Mocked launch","summary":"Mocked summary",…}]}`). `core:testing`'s `TestServer` needs a `TestScope`, which `runComposeUiTest` doesn't give; build the `MockEngine` directly as above. Assert on what the user sees. The response is fetched and stored on background dispatchers, which Compose's idling doesn't track, so wait for it with `waitUntil` ([Synchronization](#synchronization--the-v2-dispatcher-rules)). On the emulator the test also passed without it, but that depends on timing. Keep one happy path per feature plus the realistic failure paths (a `500`, no connection). E2E tests are slow: don't redo unit-level coverage at this level.

---

## Leaks

**[Project]** `LeakUiTest` (`:composeApp`) opens and leaves every route in `appRoutes` (`core:testing`) on the real graph and requires that each screen's ViewModel can be collected, on Android and iOS ([ADR 0036](../../../docs/adr/0036-memory-leaks.md)). A new screen needs nothing: the generators add its route, and Konsist (`ModuleBoundariesTest`) fails when a route is missing.

- When it names a ViewModel, open and leave that screen in a debug build: LeakCanary shows the chain of references that holds it. Usually a singleton kept a callback (`viewModel::onEvent`) or a job runs in the app's scope.
- Neither the test nor LeakCanary repairs anything: end the hold where it starts, for example drop the callback when the view goes (live: `WebPageState.onFailed`). `ActivityLeakIntegrationTest` does the same check for the activity itself, replaced as when the device is turned; its failure prints the chain of references itself (`whatHoldsActivities`).
- Another object that ends its own life (a player, a map) calls `LeakWatch.expectReleased(it)` where it is thrown away, and both the test and LeakCanary watch it.

## Robot pattern (E2E only)

When an E2E flow has 3+ test cases, or when multiple tests share the same multi-step setup/assertions, use the Robot pattern to encapsulate UI interactions. Don't reach for it on a single-screen test: the boilerplate isn't worth it there.

```kotlin
// Illustrative: in :composeApp's commonTest. The feature modules' Res is internal, so labels are literals here (see below).
@OptIn(ExperimentalTestApi::class)
class LoginRobot(private val composeUiTest: ComposeUiTest) {

    fun launchApp() = apply {
        composeUiTest.setContent { App() }   // Koin was started (and the boundary replaced) in @BeforeTest
    }

    fun enterCredentials(email: String, password: String) = apply {
        composeUiTest.onNodeWithContentDescription(EMAIL_LABEL).performTextInput(email)
        composeUiTest.onNodeWithContentDescription(PASSWORD_LABEL).performTextInput(password)
    }

    fun submit() = apply {
        composeUiTest.onNodeWithText(SIGN_IN).performClick()
    }

    fun assertOnNotes(title: String) = apply {
        composeUiTest.onNodeWithText(title).assertIsDisplayed()   // a note title the fake / MockEngine returned
    }

    fun assertWrongPasswordErrorVisible() = apply {
        composeUiTest.onNodeWithText(WRONG_PASSWORD).assertIsDisplayed()
    }

    private companion object {
        // Copies of the feature's English strings: the one place an E2E duplicates them (see "Robot pattern", note below).
        const val EMAIL_LABEL = "Email"
        const val PASSWORD_LABEL = "Password"
        const val SIGN_IN = "Sign in"
        const val WRONG_PASSWORD = "Wrong password"
    }
}
```

Each method returns `apply { … }` so calls can be chained:

```kotlin
@Test
fun login_withValidCredentials_opensNotes() = runComposeUiTest {
    LoginRobot(this)
        .launchApp()
        .enterCredentials("user@pl.com", "hunter2")
        .submit()
        .assertOnNotes("Hello")
}
```

**[KMP] Strings in an E2E Robot.** A feature's `Res` is `internal` to its module, so a Robot in `:composeApp` can't read another module's strings. In an E2E Robot:
- Prefer data the test controls: fake or `MockEngine` content, as `AppUiTest` does.
- When a label is unavoidable, keep the copied English literals in **one** companion object. This is the documented exception to "never hardcode": it breaks loudly when the copy changes, which a device run will catch. Run E2E on an English-locale device.

A Robot that drives several steps of **one** feature's screens can live in that feature's module instead, where `getString(Res.string.x)` works. Its methods are then `suspend fun`, because `getString` suspends. They are called from the `suspend` `runComposeUiTest` block, and `apply` is inline, so `suspend fun step() = apply { … getString(…) … }` compiles and chains.

---

## Synchronization helpers — when to use which

| Helper | Use when |
|---|---|
| (nothing) | The next line is a finder or assertion: it waits for idle on its own. |
| `waitForIdle()` | The next assertion is on a non-UI value (captured events, a fake's `calls`) and composition work may be pending. |
| `mainClock.autoAdvance = false` | Set before `setContent` when an endless animation is on screen, or when the test controls time itself. |
| `mainClock.advanceTimeBy(ms)` | With `autoAdvance = false`: move exactly as far as the behavior needs (a debounce, a `delay` in composition, mid-animation). |
| `waitUntil(timeoutMillis = …) { … }` / `waitUntilExactlyOneExists(…)` | The result comes from work outside Compose's clock (ViewModel or data-layer coroutines on real dispatchers). Prefer fakes you control. |

All of these are members of `ComposeUiTest` (the receiver of `runComposeUiTest`). Never reach for `Thread.sleep` or `Espresso.onIdle()`: they don't integrate with the Compose clock and don't exist on iOS.

---

## Mutation testing here is opt-in

`kotlin-mutation-testing` is an external skill and is not installed in this repo; if it isn't available, skip this section. It works on UI tests in principle, but each run costs a device/simulator boot and a full UI test cycle. Don't auto-apply.

Reach for it only when an E2E suite covers a high-value flow (auth, payments) and you want a sanity check that the assertions actually exercise the contract.

---

## Naming

| Thing | Pattern | Example |
| --- | --- | --- |
| UI test class | `<Screen or component>UiTest`: kept off the host by `HOST_EXCLUDED_TEST_PATTERNS` | `ArticleListUiTest`, `ButtonsUiTest` |
| E2E test | `AppUiTest` in `:composeApp` | `AppUiTest` |
| Robot (E2E only) | `<Screen>Robot` | `LoginRobot` (illustrative) |
| Test function | the behavior as a sentence, as in unit tests | `anError_fillsTheScreen_andRetryRefreshes` |

---

## Anti-patterns

| Anti-pattern | What to do instead |
|---|---|
| A fixed `mainClock.advanceTimeBy(2_000)` "to let things settle" | Rely on the finder's own idling, `waitForIdle()` before non-UI assertions, `waitUntil` for real-thread work. Advance the clock only with `autoAdvance = false`, by exactly the time under test. |
| Setting `mainClock.autoAdvance = true` "to be safe" | It is already the default. The useful switch is `false`, for endless animations or controlled time. |
| Asserting captured events right after a `LaunchedEffect` should have sent them | `waitForIdle()` first: under v2 the effect is queued until the test idles. |
| A screen with a shimmer or indeterminate progress, and a test that hangs | `mainClock.autoAdvance = false` before `setContent`. |
| `Thread.sleep(...)` | `waitForIdle()`, `waitUntil`, or `mainClock.advanceTimeBy(...)` with `autoAdvance = false`. |
| Reaching for `onNodeWithTag(...)` first | Use `onNodeWithText(...)` or `onNodeWithContentDescription(...)` first. Test tags are the last resort. |
| Hardcoded literals when the production text comes from `stringResource(Res.string.x)` | Read the same resource via `getString(Res.string.x)`. One source of truth. Only exception: an E2E in `:composeApp`, which can't see a feature's `internal` `Res` ([Robot pattern](#robot-pattern-e2e-only)). |
| Adding `Modifier.testTag(...)` to production "just in case" tests need it later | Only add a tag when text/contentDescription genuinely cannot identify the node. |
| Snapshot-testing every visual variant of a stateless component | Move to previews; UI tests are for behavior. |
| Single mega-test that drives the whole feature | One test per behavior; E2E covers happy path + realistic failures. |
| Robolectric / running UI tests on the host JVM | Always `runComposeUiTest` on an Android device and the iOS simulator; name classes `*UiTest` so the host run skips them. |
| A UI test class not ending in `UiTest`, or a backticked name with spaces | `*UiTest` keeps it off the host run; `thing_doesSomething_whenCondition` runs on devices. |
| `createAndroidComposeRule`, `@get:Rule`, `ComponentActivity`, `R.string` in `commonTest` | Android/JUnit4-only: use `runComposeUiTest`, `kotlin.test`, and `Res.string`. |
| The deprecated v1 `androidx.compose.ui.test.runComposeUiTest` | `androidx.compose.ui.test.v2.runComposeUiTest`. |
| Starting Koin in an E2E test and not stopping it | `stopKoin()` in `@AfterTest`; replace bindings with `loadKoinModules` after `startKoinGraph(…)` (`startAppTestKoin`). |
| A `commonTest` E2E that replaces only the `HttpClientEngine` / `AppDatabase` | On Android it fails with `NoDefinitionFoundException: android.content.Context` (the network stack needs it). In `commonTest`, replace the repository; for the real data layer, use `androidDeviceTest` with `initKoin { androidContext(…) }`. |
| Content without `AppTheme(dynamicColor = false)` | Wrap it: real theme, fixed colors. |
| A `commonTest` UI test that draws a native view (`UIKitView`, so `WebPage` too) | On iOS it fails with `LocalInteropContainer not provided`: the test scene has no place for native views. Put it in `androidDeviceTest`, and test the iOS half without Compose, as `WebPageDelegateTest` does. |
| Only running UI tests on Android, or trusting CI for them | Run `connectedAndroidDeviceTest` and `iosSimulatorArm64Test` (Mac) yourself: CI runs neither, and text input, insets, and back navigation behave differently on iOS. |
| Asserting on intermediate UI states without controlling the clock | `autoAdvance = false`, advance to the moment, assert. |
| Re-testing ViewModel logic through UI | Move to `kmp-unit-testing`. UI tests verify the UI reflects the state. |

---

## Checklist: a new UI test

- [ ] It tests screen behavior (one test per meaningful state, the events its controls send) or an E2E path; it doesn't re-test ViewModel logic or snapshot stateless components ([What to test (and what NOT to test)](#what-to-test-and-what-not-to-test)).
- [ ] `commonTest` with `androidx.compose.ui.test.v2.runComposeUiTest`; the class ends in `UiTest`, method names have no spaces, and the module has `convention.compose.ui.test` ([Tools](#tools)).
- [ ] `enablePlatformAccessibilityChecks()` is the first line of the test ([Accessibility checks](#accessibility-checks--first-line-of-every-test)).
- [ ] Content wrapped in `AppTheme(dynamicColor = false)`.
- [ ] Nodes found by text, then content description, test tag only as a last resort; strings read with `getString(Res.string.x)` ([Selecting nodes — text > content description > test tag](#selecting-nodes--text--content-description--test-tag)).
- [ ] Synchronization by the v2 rules: `waitForIdle()` before non-UI assertions, `waitUntil` for work outside Compose, `mainClock.autoAdvance = false` only for endless animations or controlled time; no fixed sleeps ([Synchronization — the v2 dispatcher rules](#synchronization--the-v2-dispatcher-rules)).
- [ ] E2E: the real Koin graph with only the device boundary replaced through `loadKoinModules`, `stopKoin()` in `@AfterTest`, the Robot pattern for suites ([E2E](#e2e), [Robot pattern (E2E only)](#robot-pattern-e2e-only)).
- [ ] Green on an Android device (`connectedAndroidDeviceTest`) and the iOS simulator (`iosSimulatorArm64Test`): label the PR `android-device` and `ios`, so their workflows run them.
