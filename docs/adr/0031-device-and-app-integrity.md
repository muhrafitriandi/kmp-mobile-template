# 0031. Device and app integrity: own small checks, a policy in the app, and no promise

- Status: Proposed
- Date: 2026-12-23
- Decided by: Phase 52 in `docs/ROADMAP.md` (KMP-5201, owner-approved 2026-12-23)
- Changed: 2026-12-25 (KMP-5901, owner): a signal the user is told about blocks the app; there is no warning they can pass
- Builds on: [ADR 0024](0024-environment-values-at-runtime.md) (environment values), [ADR 0029](0029-reporting-unexpected-failures.md) (what a failing check reports)

## Context and problem statement

An app that handles money or personal data wants to know when it runs on a risky device: developer options, a debugger, root or a jailbreak, a tool that changes the app while it runs, or a changed copy of the app. The user should be told, and the owner should see how often it happens.

Whatever runs inside the app can be changed by the person who controls the device. So the question isn't how to be certain, but how much code a hint is worth.

## Considered options

1. **A commercial or open-source protection SDK** (freeRASP, RootBeer, IOSSecuritySuite). Better kept up with new tools. But the first is closed native code that reports to its maker's servers, and the other two cover one platform each.
2. **Google Play Integrity and Apple App Attest.** The only checks an attacker can't simply patch out, because a server verifies them. They need a backend, and Play Integrity needs a Play Console project. A template has neither.
3. **Own checks**, a few lines each, behind an interface.

## Decision

Option 3, shaped so that option 2 can be added.

1. **`DeviceIntegrity.findings()`** in `core:security/integrity` answers with what was found: an `IntegritySignal` and, where it helps the user, details such as the name of an app. It never says what to do.
2. **One `IntegrityCheck` class per signal and platform**, collected by Koin. A new check is one class. One that throws is reported and counts as nothing found: a strange device must not lose the app.
3. **What to do is the app's `IntegrityPolicy`** in `:composeApp`: ignore, report or block per signal.
4. **The environment turns the checks on** (`<ENV>_CORE_SECURITY_INTEGRITY_CHECKS_BOOLEAN`): off in `dev`, where a debugger and developer options are everyday tools.
5. **The signing certificate is an environment value too** (`<ENV>_CORE_SECURITY_SIGNING_CERT_STRING`, `none` to skip). With Play App Signing it must be Google's app signing certificate from the Play Console, not the upload key's.
6. **Harmful apps are a named list** in `HarmfulApps` and `<queries>`, never `QUERY_ALL_PACKAGES`. The sheet names the app, so the user can judge.
7. **An accessibility service that is on is only counted.** Malware uses them, and so do blind users.
   - **An app that can tap in other apps is a warning of its own** (`SCREEN_CONTROL_APP`, since KMP-5205): an auto clicker, a remote control. It is found by what it can do, not by name, so there is no list to keep: its accessibility service asks for gestures and doesn't say that it is an accessibility tool (`isAccessibilityTool`). Installed is enough; it doesn't have to be on.
   - Below Android 12 a service can't say that it is a tool, so the check finds nothing there instead of warning the people who need one.
   - The manifest asks to see apps with an accessibility service (`<queries>` by intent), not every app.
8. **Other apps' windows are hidden** while the app is on screen (Android 12 and later).
9. **What the user is told about blocks the app** (KMP-5901, owner decision; before, a sheet with "Continue anyway"). Developer options, root, a hooking tool, a changed copy, a harmful app and an app that taps for the user each show `IntegritySheet`. No swipe, tap, back or button closes it, and no other sheet can cover it.
   - The sheet is drawn from what the last check found, not from an answer: `IntegrityGate` remembers no "seen it". So an app that is removed and installed again is found again without a restart, and one that is gone opens the app by itself.
   - The checks run on each return to the app and every five seconds while it is visible: in split screen or from the quick settings, the device can change without the app being left.
   - USB debugging, a debugger, an emulator and an accessibility service are still only counted.

## Consequences

- Good: no dependency, no data sent anywhere, each check readable in one screen.
- Good: the policy is a plain table with a host test.
- Bad: a skilled attacker gets past all of it. Never let it replace a check on the server.
- Bad: the lists of root and hooking tools age. They are in `KnownTools`.
- Bad: iOS has no way to tell that Developer Mode is on, and no signing check here: iOS itself refuses a changed app unless the device is jailbroken.
- Bad: an honest app that taps for its user (a macro tool, a password manager with gestures) raises the same warning as a harmful one. It now shuts the user out until they remove that app, which is why the sheet names it.
- Bad: many honest users have developer options on, and so do testers' phones and often the devices of app stores' reviewers. In an environment with the checks on they can't use the app. Turn the checks off in an environment you install from a computer (`<ENV>_CORE_SECURITY_INTEGRITY_CHECKS_BOOLEAN=false`), or move `DEVELOPER_OPTIONS` to `Report`.
- Neutral: when an app has a backend, add Play Integrity / App Attest there, with an ADR of its own.
