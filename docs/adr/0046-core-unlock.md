# 0046. `core:unlock`: only the phone's owner

- Status: Proposed. The library was chosen by the owner on 2026-12-27.
- Date: 2026-12-27
- Decided by: KMP-7001 in `docs/ROADMAP.md`. The fourth answer and class 3 were decided by the owner on 2026-12-31 (KMP-7005), the policies on the same day (KMP-7006).

## Context and problem statement

A screen should open only for the phone's owner: by fingerprint, by face, or by the phone's own passcode. iOS has `LocalAuthentication`. Android has a system prompt since version 9, which changed in 10, 11 and 16, and this template starts at Android 8.

## Considered options

1. **`androidx.biometric` 1.4.0** with its `biometric-compose`. One API from Android 7 on, the passcode as fallback included. Since 1.4 it works in any `ComponentActivity`, so `MainActivity` stays as it is.
2. **Android's own `BiometricPrompt`.** No library, but nothing for Android 8, and the differences between the versions would be our code.

## Decision

- **Option 1,** in the `androidMain` of a new module `core:unlock` and nowhere else.
- **A module of its own,** for `presentation`: an app without it has no such library, permission or text in `Info.plist`.
- **One question, five answers.** `rememberUnlock` asks and reports `UNLOCKED`, `REFUSED` (the user said no, and knows it), `NO_SCREEN_LOCK` or `NO_BIOMETRICS` (the phone misses what the policy needs, and the answer names it, because each is added on a page of its own) or `UNAVAILABLE` (the phone couldn't check now). The feature decides what that means. It never leaves the last three without a word.
- **Each feature names its policy** (`UnlockPolicy`), without a default, so the choice is visible where it is made:
  - `BIOMETRIC_OR_SCREEN_LOCK` for a screen that should be private. The passcode is a way in: whoever knows it can enroll a finger anyway, and a wet finger must not lock anyone out.
  - `BIOMETRIC_ONLY` where the passcode must not count. Always class 3. The feature has another way in, such as the account's password, and shows its button only while `isReady()`.
- **A short list, not free options.** A feature says what it needs, and can't build a combination that one of the systems refuses. "Only a fingerprint" isn't in the list: neither system lets an app choose the sensor.
- **`BIOMETRIC_ONLY` is no login by itself.** A login needs a token that only the fingerprint or face releases: a key in the Android Keystore or the Keychain, lost when a finger or face is added. Else whoever knows the passcode enrolls their own finger, and the server has no proof. That key comes with the first login, in an ADR of its own.
- **With the passcode accepted, a fingerprint or face isn't required.** With a passcode and nothing enrolled, the system asks for the passcode. Enrolling is an offer of the phone, not a condition of the app.
- **By class, never by kind.** "Fingerprint" isn't safer than "face" or the other way round: Android tests each sensor and gives it a class. Only class 3 is accepted, the strongest; class 2 may be fooled more easily, on some phones by a photo. Android 9 and 10 don't have class 3 together with the passcode, so there `BIOMETRIC_OR_SCREEN_LOCK` takes class 2 and better. Which sensor is used when a phone has several is the system's choice, and the user's. An iPhone has one kind only.
- **Nothing is stored.** Each question starts from what the phone has at that moment, so a finger that was added or removed needs no code. Whether something is unlocked is the state of a screen, and is gone with the app.

## Consequences

- Good: an app's own PIN, with its storage and its "forgot PIN", isn't needed.
- Good: no data on the device, so no `UserDataStore` ([ADR 0042](0042-remove-user-data.md)).
- Bad: from Android 11 on, someone whose face unlock is class 2 uses the fingerprint or the passcode in this app.
- Bad: away from trusted places, Android's Identity Check may refuse the passcode. The answer is then `UNAVAILABLE`.
- Bad: one more library, which brings `androidx.fragment` and `androidx.appcompat` along.
- Bad: it protects the screen, not the data. On a phone someone has taken control of, the check can be skipped. A key that only a fingerprint releases would hold there, but it can't be combined with the passcode before Android 11, and is lost when a finger is added. An app that needs it (a bank) writes its own ADR.
