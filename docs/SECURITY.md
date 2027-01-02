# Security

What the template does for each group of the OWASP Mobile Application Security Verification Standard ([MASVS](https://mas.owasp.org/MASVS/)), and what is left to the app. Go through the last column before the first release, and again when the app starts to handle money, health or identity data. This is a checklist, not a certificate: a penetration test finds what a list can't.

| Group | The template | The app |
| --- | --- | --- |
| **Storage** | Tokens in `SecureStore` (Keychain, Android Keystore). `encrypted = true` for a DataStore file, `EncryptedColumn` for a database column, `EncryptedValue` for several values of a row ([ADR 0030](adr/0030-encrypted-storage.md)). Android backups leave out the tokens, the encryption key, the database and temporary stores; other preferences are backed up. A draft in a temporary store is over after a limit you choose ([ADR 0044](adr/0044-temporary-stores.md)). On iOS, which keeps the Keychain of a deleted app, the first launch after a reinstall removes the old secrets. HTTP logs hide the sensitive headers, and crash reports carry no personal data | Decide which data is personal and encrypt it. Never log it. Call `UserData.removeAll()` on sign-out ([ADR 0042](adr/0042-remove-user-data.md)) |
| **Cryptography** | AES-256-GCM from the platform, keys made on the device, nothing written by hand | Don't put a key or a secret in the app: everything in `env.properties` can be read from the APK |
| **Authentication** | The token hook with a single-flight refresh, `UserData.removeAll()` for signing out. A login that expires leads back to the start and keeps the data until the next login ([ADR 0050](adr/0050-login-expired.md)) | The sign-in itself, which calls `UserData.removeAll()` before it stores the tokens of a different user. The server checks every request; the app only hides buttons |
| **Network** | HTTPS only on both platforms (`TransportSecurityTest`), system certificates only in release builds, optional certificate pinning | Turn pinning on for a backend you control, with a backup pin and a plan for the next certificate |
| **Platform** | `SensitiveRoute` refuses screenshots and hides the app switcher preview. Other apps' windows are hidden (Android 12 and later). Deep links and URLs go through allowlists. A web page inside the app stays on the environment's allowed sites, without scripts unless asked for ([ADR 0035](adr/0035-core-webview.md)). One exported activity | Mark every screen with a password, card or balance as `SensitiveRoute`. Treat a deep link's arguments as input from a stranger |
| **Code** | Renamed classes on Android (`check<Variant>ReadableClasses`) and a stripped binary on iOS, unexpected failures reach the crash reporter, the server can refuse a version that is too old (HTTP 426, [ADR 0049](adr/0049-update-required.md)) | The server's side of that, and your App Store address in `StorePage.ios.kt` |
| **Resilience** | Developer options, debugger, root or jailbreak, hooking tools, a changed copy, harmful apps, apps that can tap for the user (auto clickers, remote control): counted, and the app stays closed behind a sheet until they are gone ([ADR 0031](adr/0031-device-and-app-integrity.md)) | Set `<ENV>_CORE_SECURITY_SIGNING_CERT_STRING`. Check in `IntegrityPolicyImpl` that each signal that blocks should. Attestation with a server ([ADR 0032](adr/0032-no-server-attestation.md)) |
| **Privacy** | No analytics or advertising SDK, no unneeded permission. Crash reports go to Firebase Crashlytics without log lines or route arguments, and only once you add its files ([ADR 0051](adr/0051-firebase-crashlytics.md)) | No user data in an exception's message, which is sent as it is. The privacy policy, consent, the store's data safety form, and what the app collects in the iOS privacy file ([RELEASE.md](RELEASE.md#the-ios-privacy-file)) |

## Changing what happens on a risky device

`IntegrityPolicyImpl` in `:composeApp` maps each signal to an action. `Block` closes the app off behind a sheet with no way around it, until a check finds nothing. To let users with developer options in and only count them, move one line:

```kotlin
IntegritySignal.DEVELOPER_OPTIONS -> IntegrityAction.Report
```

- The checks are off in `dev` (`DEV_CORE_SECURITY_INTEGRITY_CHECKS_BOOLEAN=false`). To see the sheet on your phone, set it to `true` in `env.properties`, turn on developer options and start the app. An environment with the checks on can't be run from Android Studio: installing from a computer needs developer options. An auto clicker from the Play Store opens one too, on Android 12 and later.
- `SIGNING_CERT` is the SHA-256 of the certificate users get the app with. With Play App Signing it is in the Play Console under App integrity, **not** your upload key's.
- iOS can't tell that Developer Mode is on, and no check inside the app stops a skilled attacker.