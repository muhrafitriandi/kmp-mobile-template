# Releasing

A release is one merge: release-please's release PR. Everything after it runs in CI and ends with store-ready files on
the GitHub release. Store upload (Play, TestFlight) is still done by hand. Automating it needs an ADR that picks the
tool (`docs/adr/`).

## How a release happens

1. Conventional Commits land on `main`. `release-please.yml` keeps one open PR, "chore(main): release X.Y.Z", with the
   next version (from the commit types: `fix` → patch, `feat` → minor, `!`/`BREAKING CHANGE` → major) and the
   `CHANGELOG.md` entry.
2. Merging that PR bumps `project-version-name` in `gradle/libs.versions.toml` and `MARKETING_VERSION` in
   `iosApp/Configuration/Config.xcconfig`, tags `vX.Y.Z` and creates the GitHub release.
3. In the same run, `release-please.yml` calls:
   - `release-android.yml` (Linux): `bundleProdRelease` (the `prod` flavor), signed with the upload key,
     `jarsigner -verify`, then `kmplate-X.Y.Z-<code>.aab` and `kmplate-X.Y.Z-<code>-mapping.txt` are attached to the
     release.
   - `release-ios.yml` (macOS): `xcodebuild archive` of the `KMPlate Prod` scheme (`Release-Prod`), signed with the
     distribution certificate and the App Store profile, then `-exportArchive`. `kmplate-X.Y.Z-<code>.ipa` and
     `kmplate-X.Y.Z-<code>-dSYMs.zip` are attached to the release.
4. Download the AAB and the IPA from the release and upload them: the AAB in Play Console (internal testing track
   first), the IPA with Transporter or `xcrun altool`, then TestFlight.

The release jobs are called from release-please instead of listening for the tag: a tag pushed with the workflow
token starts no workflow.

## Versioning

| | Android | iOS | Source |
| --- | --- | --- | --- |
| Name | `versionName` | `CFBundleShortVersionString` (`MARKETING_VERSION`) | `project-version-name`, bumped by release-please |
| Build number | `versionCode` | `CFBundleVersion` (`CURRENT_PROJECT_VERSION`) | derived: `major * 1_000_000 + minor * 1_000 + patch` |

- Nobody edits a version by hand. `./gradlew -q :androidApp:printAppVersion` prints `<name> <code>`.
- Minor and patch stay below 1000 (the build fails otherwise). Pre-release names (`1.2.0-beta`) are refused: the stores
  need plain numbers. Test builds go through the internal track and TestFlight instead.
- Both stores get the same build number for a version, so a crash report from either names the same release.
- `CURRENT_PROJECT_VERSION = 1` in `Config.xcconfig` is only for local builds. CI passes the real one.

## Xcode version

Apple refuses an upload built with an Xcode that is too old ([upcoming requirements](https://developer.apple.com/news/upcoming-requirements/)).
Since April 28, 2026 it must be Xcode 26 or newer. `release-ios.yml` and `ios.yml` pin the version in `DEVELOPER_DIR`, so the
tests and the release use the same one. Move it in both files together with Kotlin: take the newest Xcode that
[Kotlin lists](https://kotlinlang.org/docs/multiplatform/multiplatform-compatibility-guide.html) for its version (26.4 for
Kotlin 2.4.21, 27.0 for Kotlin 2.5.0), and the runner image that has it.

The release build starts by comparing its iOS SDK with `MIN_IOS_SDK` in `release-ios.yml` and stops when it is older. When
Apple announces a new minimum, raise that number on its date. The next one is the
[iOS 27 SDK from April 2027](https://developer.apple.com/app-store/submitting/).

## Environments

The release builds `prod` on both platforms: the `PROD_*` repo Variables (README, [CI](../README.md#ci)) must be set,
or the build fails (no silent fallback). `dev` and `qa` builds come from the same commit as the
`dev` / `qa` flavors or the `KMPlate Dev` / `KMPlate QA` schemes, and aren't released.

## Signing secrets

Set once in **Settings → Secrets and variables → Actions**. None of them are ever committed.

### Android (Secrets)

Play App Signing keeps the app signing key. CI signs with your **upload key**.

Locally, put the same four names in your git-ignored `env.properties` to sign release variants with your upload key.
They are build-only keys: the build reads them, and they never reach the app. Environment variables with the same name win.
Use forward slashes in the path (`C:/keys/upload.jks`): a backslash is an escape character in a `.properties` file. A
relative path is resolved from the project root.

```properties
ANDROID_KEYSTORE_PATH=/path/to/upload.jks
ANDROID_KEYSTORE_PASSWORD=your-keystore-password
ANDROID_KEY_ALIAS=upload
ANDROID_KEY_PASSWORD=your-key-password
```

Without any of the four, `devRelease` and `qaRelease` are signed with the debug key, so they still run from Android
Studio. `prodRelease` is what ships, so it never is: building its APK or AAB without the upload key fails and says which
variables to set (syncing and `check` still work). Setting only some of the four fails every build.

| Secret | Value |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | the upload keystore, `base64 -w0 upload.jks` (macOS: `base64 -i upload.jks`) |
| `ANDROID_KEYSTORE_PASSWORD` | the keystore password |
| `ANDROID_KEY_ALIAS` | the key alias |
| `ANDROID_KEY_PASSWORD` | the key password |

Make an upload key once with:

```bash
keytool -genkeypair -v -keystore upload.jks -alias upload -keyalg RSA -keysize 4096 -validity 10000
```

Keep the keystore and its passwords in a password manager. If the upload key is lost, Play support can reset it. Losing
the app signing key can't be fixed, which is why Play holds it.

### iOS (Secrets, plus one Variable)

| Name | Kind | Value |
| --- | --- | --- |
| `IOS_CERTIFICATE_P12_BASE64` | Secret | the Apple Distribution certificate with its private key, exported from Keychain Access as `.p12`, then base64 |
| `IOS_CERTIFICATE_PASSWORD` | Secret | the `.p12` export password |
| `IOS_PROVISIONING_PROFILE_BASE64` | Secret | the App Store provisioning profile for the prod bundle id (`APP_BUNDLE_ID` in `Prod.xcconfig`), base64 |
| `IOS_TEAM_ID` | Variable | the 10-character Apple team id |

The certificate expires after a year and the profile with it. Renew both, then update the two secrets.
The workflow fails with the name of any secret that is missing.

## Crash reports

Crashes and unexpected failures go to Firebase Crashlytics ([ADR 0051](adr/0051-firebase-crashlytics.md)). An environment sends reports as soon as it has its two files from the Firebase console. Without them the app builds and only logs.

### Set up Firebase, once

1. Open the [Firebase console](https://console.firebase.google.com) and create a project. Turn Google Analytics off: nothing here needs it. Use one project for dev and qa and another for prod, so that test crashes and access stay apart.
2. Add an Android app and an iOS app for each environment, with the id of `project-application-id` in `gradle/libs.versions.toml` plus the environment's suffix (`.dev`, `.qa`, none for prod). The id must match exactly.
3. Download the two files of each environment. Skip the other steps the console shows: they are done.
4. In each project open **Crashlytics** and choose each app once.
5. For your own builds, put the files here. Git ignores them:

   | Environment | Android | iOS |
   | --- | --- | --- |
   | dev | `androidApp/src/dev/google-services.json` | `iosApp/Firebase/dev/GoogleService-Info.plist` |
   | qa | `androidApp/src/qa/google-services.json` | `iosApp/Firebase/qa/GoogleService-Info.plist` |
   | prod | `androidApp/src/prod/google-services.json` | `iosApp/Firebase/prod/GoogleService-Info.plist` |

6. For the release jobs, add the files as repo Secrets, with the whole text of the file as the value:

   | Secret | File |
   | --- | --- |
   | `PROD_GOOGLE_SERVICES_JSON` | `google-services.json` of prod |
   | `PROD_GOOGLE_SERVICE_INFO_PLIST` | `GoogleService-Info.plist` of prod |
   | `DEV_GOOGLE_SERVICES_JSON`, `DEV_GOOGLE_SERVICE_INFO_PLIST` | the same of dev. Optional: a `release-dry-run` then checks the uploads too |

The files hold no password. They are left out of Git so that a copy of this repository never reports into your project.

### Check that it works

Do this once per environment, and after every update of Firebase, NSExceptionKt or Kotlin:

1. Put `error("Crash check")` in a click handler of a `devRelease` build and tap it, without a debugger attached.
2. Open the app again: iOS sends the report then, and Android if it couldn't before.
3. The crash is in the console within a few minutes, once, with the function name, file and line, and "Screen: …" under **Logs**.

Don't commit the line.

### What is sent

- **Crashes**, with the message and the stack trace exactly as they are. Never put user data in an exception's message.
- **Unexpected failures** that an error boundary caught ([ADR 0029](adr/0029-reporting-unexpected-failures.md)). Crashlytics keeps the last 8 of a session and sends them at the next start.
- **The screens before it**, by name and without arguments, the version, `build_type`, and the phone's model, system, free memory and storage.
- **No log lines**, and no user unless you call `CrashReporter.setUserId` with an id that means nothing outside your app.

Google deletes reports after 90 days.

### Privacy

- Name crash reports in your privacy policy, in Play's data safety form (crash logs, diagnostics) and in App Store Connect (crash data, other diagnostic data; not linked to the user unless you call `setUserId`, not used for tracking). Firebase brings its own iOS privacy file, so `PrivacyInfo.xcprivacy` needs no change for it.
- **If you need consent first**, as you may in the EU, turn collection off in `AndroidManifest.xml` (`<meta-data android:name="firebase_crashlytics_collection_enabled" android:value="false" />`) and `Info.plist` (`FirebaseCrashlyticsCollectionEnabled` = `NO`), and call `setCrashlyticsCollectionEnabled(true)` in each `CrashlyticsReporter` once the user agrees. Crashlytics remembers the answer.

## The iOS privacy file

`iosApp/iosApp/PrivacyInfo.xcprivacy` tells Apple what the app collects, and why it calls system functions that could be used to recognize a phone. Apple can refuse an upload without it. The libraries are linked into the app, so the file also answers for them:

| Apple's category | Who calls it | Reason |
| --- | --- | --- |
| File timestamp (`stat`, `fstat`, `lstat`) | SQLite, Okio, Skia | `C617.1`: the app's own files |
| Disk space (`statfs`) | SQLite | `E174.1`: writing its file |
| User defaults | `LanguageSetting` in `core:platform` | `CA92.1`: the app's own settings |

- **What the app collects is yours to fill in.** The list is empty, because the template has no analytics and no server of its own. Add what your app sends (an email address, a photo) to `NSPrivacyCollectedDataTypes`, and give the same answers in App Store Connect.
- **A new iOS library** can need a category more, or bring a privacy file of its own. The release check names what is missing. `0A2A.1`, which some guides name for files, is only for an SDK, not for an app.

## The iOS encryption answer

Apple asks at every upload whether the app uses encryption that isn't exempt from export rules. `ITSAppUsesNonExemptEncryption` in `iosApp/iosApp/Info.plist` answers **no**, because on iOS everything is encrypted by the system itself: HTTPS (`URLSession`), stored data (CryptoKit) and the Keychain.

- **This is a legal statement by whoever publishes the app.** Check it for your app. The exemption covers the upload; a yearly report to the U.S. government may still apply ([Apple's page](https://developer.apple.com/documentation/security/complying-with-encryption-export-regulations)).
- **Look at it again before you add encryption that iOS doesn't provide:** a library that brings its own (OpenSSL, SQLCipher, a VPN or chat protocol), or an algorithm of your own. Apple can then ask for documents, for example to sell in France.

## Check a release before making one

Label any PR `release-dry-run`. Both release workflows run the same steps without secrets:

- Android: a `dev` AAB signed with a throwaway key, installed with bundletool on an API 34 emulator and started. The
  run fails if the app doesn't start or crashes.
- iOS: an unsigned archive of `KMPlate Dev`, with the version, build number and bundle id checked in its `Info.plist`.
  It also checks that the binary is stripped and that the dSYMs belong to it. It fails when the app calls a
  system function that [the privacy file](#the-ios-privacy-file) gives no reason for, or when
  [the encryption answer](#the-ios-encryption-answer) is missing. The archive is kept as a 3-day workflow
  artifact.

Nothing is published. Run it after changing R8 rules, signing, the version scheme or the Xcode project.

## Release checklist

- [ ] `main` is green: `ci`, plus the nightly `iOS` run
- [ ] The release PR's `CHANGELOG.md` reads well (edit the commits' PR titles, not the file)
- [ ] `PROD_*` Variables and the signing secrets are set
- [ ] Merge the release PR (an admin, with "bypass rules": the workflow token starts no `ci` on it)
- [ ] Both release jobs are green and the release has the AAB, mapping, IPA and dSYMs
- [ ] Upload the AAB to the Play internal track and the IPA to TestFlight. Smoke-test both
- [ ] Crashlytics shows the new version, without "missing dSYM" ([Crash reports](#crash-reports))
- [ ] Promote: Play staged rollout (for example 10 % → 50 % → 100 %), App Store phased release

## Rollback

Stores never take a lower build number, so there is no going back to an older binary. Roll forward instead:

1. **Stop the spread.** Play Console: halt the staged rollout. App Store Connect: pause the phased release (or remove
   the version from sale in an emergency).
2. **Fix on `main`.** `git revert` the faulty commits (or fix them) with a `fix:` commit. release-please opens a patch
   release (X.Y.Z+1).
3. **Ship it** through the checklist above. For iOS, ask for an expedited review if users are affected.
4. A broken *workflow* (not app) on a release: fix the workflow on `main`, then re-run the failed release job from the
   Actions tab. `gh release upload --clobber` replaces the files on the existing release.

## Reading a crash of a release

Crashlytics shows crashes with their names: the release jobs send it the files. Read one by hand when it comes from elsewhere (Play Console, a user's log).

A release build hides its names: R8 renames the Android classes, and Xcode strips the iOS binary (Kotlin/Native has no
obfuscator, so class names stay in it as text). Both jobs fail when that didn't happen: `checkProdReleaseReadableClasses`
on Android, a check of the binary on iOS. What turns a stack trace back into names stays on each GitHub release, so
crashes from an old version can still be read.

Android, with the release's `mapping.txt` (`retrace` is in the Android SDK's `cmdline-tools`):

```bash
retrace kmplate-X.Y.Z-<code>-mapping.txt stacktrace.txt
```

iOS, with the dSYM from the release's zip, and the load address and frame address from the crash report:

```bash
atos -arch arm64 -o KMPlate.app.dSYM/Contents/Resources/DWARF/KMPlate -l <load address> <address>
```
