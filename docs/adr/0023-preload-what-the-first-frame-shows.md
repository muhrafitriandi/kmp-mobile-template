# 0023. Preload what the first frame shows

- Status: Proposed
- Date: 2026-12-19
- Decided by: the owner chose this design on 2026-12-19 (Phase 37 review of #174), over a per-value "not known yet" state; this ADR records it for acceptance
- Supersedes: the last bullet of ADR 0013, point 3 ("The shell … renders at once with the default, never with `?: return`")

## Context and problem statement

At launch the UI showed values that then jumped. A user who chose the dark theme saw the light one first. A setting shown in a screen started at its default and switched a frame later. A button that depends on a stored flag, such as a biometric login icon, would appear after the screen was already drawn.

The cause is the same every time. `KeyValueStore.data` is a `StateFlow` that holds the file's **default** until the file is read, so nothing can tell "the default" from "not read yet". The read takes milliseconds, but it is asynchronous, and the first frame comes before it.

The first fix (#174, first version) made "not read yet" a state of its own: `Appearance?`, a nullable settings model and a wait limit in a ViewModel. The owner rejected it: every value that must not flash would need its own nullable state and its own wait. With 100 settings that's 100 special cases to write and to forget.

## Considered options

1. **A "not known yet" state per value** (the first version): each consumer handles null, and each needs its own limit. It doesn't scale.
2. **Read every store synchronously before the first frame:** blocks the main thread on disk I/O, which the project forbids (`kotlin-coroutines`, main safety), and doesn't fit DataStore's API.
3. **Declare what the first frame needs, and hold the first frame until it is read.** A store is marked once, where it is bound; one gate in the app waits for every marked store, with one time limit. After that, a store's `data.value` is the stored value, and no consumer handles "not read yet".

## Decision

Option 3.

- **`Preload`** (`core:common`, `startup`) is one piece of work the first frame waits for: a name and a `suspend` block.
  - A preferences file becomes one when its store is a `PreloadedKeyValueStore` (`KeyValueStoreFactory.createPreloaded`, since KMP-4201): the store is itself the `Preload`, and its `await()` returns only once `value` holds the read value. A missing file or a corrupt one also ends the read, with the default.
  - Other startup reads can be a `Preload` too, such as a secure-store flag.
- **A feature declares it as a `@Single(binds = [Preload::class])` class of its own**: `internal class AppSettingsStore(factory: KeyValueStoreFactory) : PreloadedKeyValueStore<AppSettingsPreferences> by factory.createPreloaded(…)`. A class is its own Koin key; `binds` is needed because Koin binds a class only to the interfaces it names, and `Preload` is inherited through `PreloadedKeyValueStore`; functions returning `Preload` would all be one key and replace each other. (Until KMP-4102 this was a `@Named` function, until KMP-4201 a separate `AppSettingsPreload` class.)
- **What to preload is decided per file, not per key.** A DataStore file is read whole, so preloading one key costs the same as preloading its file.
  - Values the first frame shows go in a small preloaded file.
  - Every other file is read when first used. Its `data` waits for the file and `current()` too, so nothing reads a placeholder (KMP-4201).
- **`LaunchGate`** (`:composeApp`, `startup`) receives every `Preload` through Koin. It runs them side by side, from the moment it is first asked for, and exposes `isOpen`.
  - With none declared, it is open from the start. That is the empty shell after `remove-samples.sh`.
  - After `LaunchGate.LIMIT` (1 s) it opens anyway and logs the late preloads by name, so a slow or broken file never keeps the app closed.
- **The first screen's content is waited for too** (since KMP-4803). An open gate isn't enough: a start screen that reads its list from the database is still blank, and building the first rows of an app start takes the main thread a while.
  - `StatefulContent` (`core:presentation`) holds the launch screen while it is loading and has no skeleton to show (`showLoading = false`), so a feature does nothing for it and can't forget it. It is never held for a download: that has a skeleton.
  - It finds the shell's `LaunchScreenHolds` through a `CompositionLocal`, which is null in previews and in tests of one screen. A call in each Entry was tried first: easy to forget, and it repeated what the screen already says.
  - `AppShell` composes the screens behind `LaunchCover`, the launch screen continued in the app's background color. The cover goes when nothing holds it, or after `FIRST_SCREEN_LIMIT` (2 s). iOS takes its launch screen down at the first frame, so there the cover is what the user sees.
- **The platforms wait in one place.**
  - Android's `MainActivity` keeps its splash screen until `App(onFirstScreen = …)` says the cover is gone, so `:androidApp` sees no type of the launch. `Theme.App`, the window theme behind the first frame, follows day/night (`values-night/themes.xml`).
  - `AppShell` draws nothing, and creates no ViewModel, until the gate opens. iOS shows its launch screen's background for those milliseconds.
- **Consumers read the stored value as if it had always been there.**
  - A ViewModel created after the gate opens starts its collection in `init` on `Dispatchers.Main.immediate`. A store-backed flow, a `StateFlow` mapped with no dispatcher switch, delivers the stored value synchronously, so the first state is the stored one.
  - `AppearanceSource.appearance` is a plain `Flow` for that reason. A `stateIn` copy in another scope would lag behind the store.
  - `Appearance` and the settings screen's model are never null.

## Consequences

- Good:
  - One declaration per file, and no loading logic in any screen or ViewModel. The rule is the same for one setting or a hundred.
  - The theme, the settings screen and any stored flag (the biometric icon) have their stored value on the first frame.
- Good: the gate is tested by itself (`LaunchGateTest`: open with nothing to wait for, all preloads awaited side by side, the limit and its log line), and so is the store's first read (`KeyValueStoreIntegrationTest`).
- Bad:
  - The first frame waits for the slowest preload: milliseconds for a small file, never more than the limit. That's why preloading is opt-in per file and not the default for every store.
  - A value derived in another scope (`stateIn`) is not covered. Keep derived flows plain (`map`), as the rule in `kmp-data-layer` says.
- The splash screen stays longer, by about the time the list area used to be blank (KMP-4803 in the roadmap has the measurement).
- App UI tests set their content with `setShellContent`, which waits for the shell to draw. They run the app's stores on real files in a fresh temporary directory (`testAppDirectories()` from `core:testing`) instead of faking the repositories behind them.
