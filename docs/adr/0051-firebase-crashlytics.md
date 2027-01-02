# 0051. Crash reports go to Firebase Crashlytics

- Status: Proposed
- Date: 2027-01-02
- Amends: [ADR 0006](0006-android-only-libraries-in-the-android-shell.md) (one more row in its table)
- Builds on: [ADR 0029](0029-reporting-unexpected-failures.md) (what is reported, without user data)

## Context and problem statement

`CrashReporter` only logs on the phone. A crash on someone else's phone is never seen, and a release build's stack trace can't be read without the files of that release.

## Considered options

1. **Crashlytics through Google's own SDKs, one in each app shell.** Free, without a limit on reports. The release APK grows by 250 KiB (3 %).
2. **Crashlytics through a KMP wrapper** (GitLive). One dependency for both platforms, but it covers all of Firebase and follows Google's releases later. Our interface is three functions, so there is little to wrap.
3. **Sentry's KMP SDK.** One API for both platforms and more context per report. Its free plan is limited in reports and people, and its full Android SDK adds 3.7 MiB; the core alone is as small as Crashlytics.

## Decision

- **Option 1.** `:androidApp` and `iosApp` each have a `CrashlyticsReporter` that implements `CrashReporter` and is handed to `initKoin`. Shared code doesn't know Firebase (`ModuleBoundariesTest`).
- **Crashlytics catches uncaught exceptions itself.** `UncaughtExceptionReporter` now only logs them, so a crash is one report, never two.
- **NSExceptionKt** (`com.rickclephas.kmp:nsexception-kt-core` and its Swift package) gives an iOS crash its Kotlin exception, message and causes. Without it, every Kotlin crash on iOS looks like the same abort.
- **Firebase's own settings files, one per environment**, not `env.properties`: the Gradle plugin and Google's upload tool read the files themselves. They aren't committed. An environment without its file builds as before and sends nothing.
- **No Google Analytics.** Breadcrumbs are our own (`CrashReporter.log`): the screens by type, never their arguments.
- **Log lines are not sent.** A log line can hold a route's arguments or a server's answer. What a report should show goes through `CrashReporter.log` on purpose.
- **Each report names its `build_type`**, because debug and release builds of an environment are one app in the console. Device, system, app version and the environment (an app of its own) come with every report.

## Consequences

- Good: readable crashes of every phone, with the screens before them. The release jobs upload `mapping.txt` and the dSYMs.
- Good: reports wait on the phone without a connection. Android sends a crash at once if it can, iOS at the next start.
- Bad: a crash's message and stack trace are sent as they are. Crashlytics has no way to change a crash before it leaves the phone, so an exception message must never hold user data.
- Bad: NSExceptionKt calls a function of Crashlytics that isn't public. An update of `firebase-ios-sdk` needs the crash check in `docs/RELEASE.md`.
- Bad: building iOS downloads Firebase's Swift packages the first time.
- What it keeps on the device: unsent reports, and the id given to `setUserId`. `UserData.removeAll()` takes the id out of later reports. A report that is already waiting still goes out.
- Your app: Google is a processor of this data. Name it in the privacy policy and the stores' forms, and decide whether you need consent first (`docs/RELEASE.md`, "Crash reports").
- [ADR 0048](0048-push-notifications.md) (push, on hold) planned Firebase's values in `env.properties`. If push is built, it uses these files instead.
