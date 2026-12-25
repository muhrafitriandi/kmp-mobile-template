# 0036. Finding memory leaks

- Status: Proposed
- Date: 2026-12-25
- Decided by: KMP-5701 and KMP-5702 in `docs/ROADMAP.md`

## Context and problem statement

A singleton that keeps a callback of a screen keeps the screen's ViewModel, its state and on Android its `Activity`. Nothing fails: memory grows until the system stops the app. LeakCanary finds this on Android, but it watches activities, fragments and their ViewModels. This app has one `Activity` and its ViewModels belong to Navigation 3 entries, so a leaked screen would go unseen. iOS has no such tool that runs by itself.

## Considered options

1. **LeakCanary alone.** Sees a leaked `Activity`, not a leaked screen. Android only.
2. **LeakCanary's test library in the device tests.** The same gap, and a heap dump per check.
3. **Our own signal**, which LeakCanary and the tests both listen to.

## Decision

Option 3.

1. **`LeakWatch.expectReleased(target)`** (`core:common`) says that an object's life is over. `MviViewModel` calls it when it is cleared, so every screen is covered without code in a feature; `WebPage` calls it for its web view. A new long-lived platform object that is thrown away calls it too.
2. **Debug builds send it to LeakCanary** (new library, `:androidApp` `src/debug` only, a row in [ADR 0006](0006-android-only-libraries.md)), which shows what holds the object. Release builds connect nothing and contain no LeakCanary class.
3. **Tests hold weak references** (`ReleaseWatcher` in `core:testing`): they open and leave every screen of the app, then require that each ViewModel can be collected, on Android and iOS. They run with the other UI tests: nightly, and on a pull request only with the `android-device` or `ios` label.

4. **The activity and web views have a test of their own** (KMP-5905, Android): the app's activity is replaced twice, and a web page fails twice, with the same check at the end. When the activity is still held, the test takes a heap dump and prints the chain of references, with LeakCanary's analyzer (`shark-android`, `:composeApp` device tests only).

Nothing here repairs a leak: LeakCanary and the tests name it, and a person ends the hold. The first one found was a web view kept by the "back" callback of its page's state while the failure was shown; the state now drops the callback when the page fails.

A screen is watched through its ViewModel: what a screen hands out (`viewModel::onEvent`, an effect collector) holds it.

## Consequences

- Good: a leak has a test that names the class, on both platforms, and a tool that names the holder on Android.
- Good: no heap dump unless the activity test has already failed, so the check takes seconds.
- Bad: a screen without a `MviViewModel` isn't watched, and neither is a leaked object nobody announced.
- Bad: debug builds pause for a moment when LeakCanary finds something. Switch it off for a session in the "Leaks" app.