# 0046. `core:unlock`: only the phone's owner

- Status: Proposed. The library was chosen by the owner on 2026-12-27.
- Date: 2026-12-27
- Decided by: KMP-7001 in `docs/ROADMAP.md`

## Context and problem statement

A screen should open only for the phone's owner: by fingerprint, by face, or by the phone's own passcode. iOS has `LocalAuthentication`. Android has a system prompt since version 9, which changed in 10, 11 and 16, and this template starts at Android 8.

## Considered options

1. **`androidx.biometric` 1.4.0** with its `biometric-compose`. One API from Android 7 on, the passcode as fallback included. Since 1.4 it works in any `ComponentActivity`, so `MainActivity` stays as it is.
2. **Android's own `BiometricPrompt`.** No library, but nothing for Android 8, and the differences between the versions would be our code.

## Decision

- **Option 1,** in the `androidMain` of a new module `core:unlock` and nowhere else.
- **A module of its own,** for `presentation`: an app without it has no such library, permission or text in `Info.plist`.
- **One question, three answers.** `rememberUnlock` asks and reports `UNLOCKED`, `REFUSED`, or `NO_SCREEN_LOCK`: the phone has neither passcode, fingerprint nor face, so there is nothing to ask for. The feature decides what that means.
- **The passcode is always a way in.** Whoever knows it can enroll a finger anyway, and a wet finger must not lock anyone out.
- **Every kind of fingerprint and face Android accepts** (class 2 and better). Class 3 together with the passcode doesn't exist on Android 9 and 10.
- **Nothing is stored.** Whether something is unlocked is the state of a screen, and is gone with the app.

## Consequences

- Good: an app's own PIN, with its storage and its "forgot PIN", isn't needed.
- Good: no data on the device, so no `UserDataStore` ([ADR 0042](0042-remove-user-data.md)).
- Bad: one more library, which brings `androidx.fragment` and `androidx.appcompat` along.
- Bad: it protects the screen, not the data. On a phone someone has taken control of, the check can be skipped. A key that only a fingerprint releases would hold there, but it can't be combined with the passcode before Android 11, and is lost when a finger is added. An app that needs it (a bank) writes its own ADR.
