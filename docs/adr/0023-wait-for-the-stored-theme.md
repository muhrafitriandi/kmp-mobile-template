# 0023. The app waits for the stored theme before its first frame, with a time limit

- Status: Proposed
- Date: 2026-12-19
- Decided by: the approach is in the Cycle 4 roadmap (Phase 37) the owner approved on 2026-12-19; this ADR records it for acceptance
- Supersedes: the last bullet of ADR 0013, point 3 ("The shell … renders at once with the default, never with `?: return`")

## Context and problem statement

A user who chose the dark theme saw the light one first at every launch (owner report, 2026-12-19). ADR 0013 made the shell draw at once with the source's current value, and `SettingsAppearanceSource` starts as a fresh install's look (follow the system) until its DataStore file is read. So the first frames had the wrong theme, and the Android window theme behind them was always light.

The read takes milliseconds, but it is asynchronous. The question is what the app shows until it ends.

## Considered options

1. **Keep drawing at once with the default** (ADR 0013): the flash stays, on every launch where the choice differs from the system.
2. **Read the store synchronously before the first frame:** blocks the main thread on disk I/O, which the project forbids (`kotlin-coroutines`, main safety), and doesn't fit DataStore's API.
3. **Draw nothing until the choice is known, with a time limit.** Android keeps its splash screen meanwhile (`core-splashscreen`, already in the stack). iOS keeps showing its launch screen's background for those milliseconds.

## Decision

Option 3.

- `AppearanceSource.appearance` is `StateFlow<Appearance?>`: null means "not known yet". `SettingsAppearanceSource` starts at null and becomes the stored choice once the store answers.
- `AppearanceViewModel` passes on the known value. With no source (no settings feature), it uses the system's look at once. If the source hasn't answered after `APPEARANCE_WAIT_LIMIT` (1 s), it uses the system's look until the source does, so a broken store never holds the app.
- `AppShell` draws nothing while the appearance is null (`?: return`). Its first frame has the user's theme.
- Android: `MainActivity` keeps the splash screen while the appearance is null (`setKeepOnScreenCondition`). It asks `appearanceKnown()` in `:composeApp` (Koin's `getViewModel()` on the activity), which returns the same `AppearanceViewModel` instance the composition uses (same `ViewModelStore`, same key), so the thin `:androidApp` shell never sees a ViewModel. `Theme.App`, the window theme behind the first frame, follows day/night (`values-night/themes.xml`).

## Consequences

- Good: the app never draws a theme the user didn't choose. No flag or second source of truth is added: the `Appearance?` is the state.
- Good: the shell still depends on no feature (ADR 0013's point stays).
- Bad: the first frame comes a few milliseconds later. The splash screen covers it on Android; on iOS the launch screen shows that much longer.
- Bad: the system's own launch screen (Android 12+ splash background, iOS launch screen) follows the system theme, not the app's. The OS draws it before the app's code runs, so no app can change that.
