# 0022. `core:platform` and the Phase 35 platform services

- Status: Proposed
- Date: 2026-12-15
- Decided by: the owner left the Phase 35 item choice to the implementation (2026-12-15); this ADR records it for acceptance

## Context and problem statement

Phase 35 offered four vendor-free platform services, each to be picked by the owner: app lifecycle, runtime permissions, external intents, and in-app review / update prompts. The owner asked for whatever is clean, reusable, testable and in line with best practice. The project's own rule (`kmp-project-conventions`) is that an abstraction comes with its first real user, never ahead of it.

What the app needs today:
- The article detail opens the article's link outside the app, through Compose's `LocalUriHandler` in its Entry. This is untested and takes any scheme.
- An article can't be shared. Sharing is the most common platform action in a reader app.
- On iOS the background-tasks sample gets `ScheduleError.NotPermitted` when Background App Refresh is off. The only fix is in the system settings, which the app can't open today.
- The articles list refreshes when its screen is created, but not when the user comes back to the app hours later.
- No feature uses the camera, location or notifications. No store SDK is in the stack.

## Decision

**Adopt external actions, in a new presentation-side module `core:platform`:**

```kotlin
interface ExternalActions {
    fun openUrl(url: String): EmptyResult<ExternalActionError>
    fun shareText(text: String, subject: String? = null): EmptyResult<ExternalActionError>
    fun openAppSettings(): EmptyResult<ExternalActionError>
}
sealed interface ExternalActionError : Error { UnsupportedUrl; NoHandler }
```

- **Android:** intents started from the application context as a new task (`ACTION_VIEW`, a chooser around `ACTION_SEND`, `ACTION_APPLICATION_DETAILS_SETTINGS`). A missing handler is a typed error, not a crash.
- **iOS:** `UIApplication.openURL`, a `UIActivityViewController` presented over the top view controller (anchored as a popover on iPad), and `UIApplicationOpenSettingsURLString`.
- **`openUrl` takes an allowlist of schemes** (`https`, `http`, `mailto`, `tel`), checked in common code. `file:`, `content:`, `intent:`, `javascript:` and custom schemes never reach another app, whatever a server sends.
- **ViewModels get `ExternalActions` by injection** and call it from a `UiEvent` handler. Like `Navigator`, it is an interface over a side effect, so a ViewModel test checks the call with `FakeExternalActions` (`core:testing`) instead of an effect the Entry would have to perform untested.
- **Module rules:** feature `presentation` modules may use it (`CoreModules.FOR_PRESENTATION`), and `core:testing` may (`FOR_TESTING`). Data and domain may not: handing the user to another app is a UI decision. It depends only on `core:common` and adds no library.
- "Compose an email" is not a separate call: `openUrl("mailto:…")` covers it. An in-app browser (Custom Tabs, `SFSafariViewController`) would need `androidx.browser`, a new library, so it waits for a feature that needs it.

**Adopt app lifecycle in its Compose form, without a new interface.** Compose Multiplatform already maps the Android activity and the iOS app lifecycle onto `Lifecycle` (`ON_START` when the app returns to the foreground). A screen that should catch up when the user comes back sends a `UiEvent` from `LifecycleStartEffect` in its Entry. The articles list does this to refresh stale data. A process-wide `AppLifecycleObserver` `Flow` has no user: nothing outside the UI reacts to foreground and background (background work has its own platform scheduling, Phase 34). It waits for one.

**Don't adopt runtime permissions or in-app review / update prompts:**
- **Permissions:** no feature uses a permission. iOS needs a usage string in `Info.plist` for each permission an app can request, and App Review rejects apps that declare purposes they don't use. A controller for camera, location and notifications would ship three of those for nothing. The first feature that needs a permission adds a `PermissionController` here, with that permission only.
- **Review and update prompts:** an interface without the Play / App Store SDKs behind it does nothing. The SDK, and the interface with it, come through an ADR when an app wants them.

## Consequences

- Good: sharing, opening links and opening settings are typed, tested on both platforms, and testable from a ViewModel with a fake. A server can't make the app open a dangerous URL.
- Good: no new library, and nothing to remove for an app that doesn't use them.
- Bad: one more core module. It is small, and `remove-samples.sh` keeps it: open link and app settings are needed by most apps.
- Bad: an app that needs permissions or store prompts writes that part itself. This ADR says where it goes.
