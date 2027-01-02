# 0006. Android-only libraries in the Android shell

- Status: Accepted
- Date: 2026-12-05
- Supersedes: the "Chucker" entry in the rejected list of [ADR 0004](0004-network-config-and-storage-patterns.md)

## Context and problem statement

The approved stack (`kmp-project-conventions`, section 7) allows only libraries that work in `commonMain` for Android and iOS, or that sit behind a `commonMain` interface. Some tools that every production Android app uses exist only on Android, and have no place in shared code:
- an HTTP inspector for debug builds;
- the splash-screen compat library;
- baseline profiles.

ADR 0004 rejected Chucker as "Android-only". The question is whether such libraries may be used at all, and where.

## Decision

Android-only libraries are allowed **in the Android shell only**, each listed here:
- They live in `:androidApp` (or a dedicated Android-only module such as `:baselineprofile`), never in a `commonMain` source set and never in `core:*` or `feature:*`.
- Shared code doesn't know they exist. When shared code must call into one, it goes through a hook that `core:*` declares in `androidMain` with an empty default. `:androidApp` fills the hook in.
- Each one needs an equivalent on iOS, or a documented reason why iOS needs none.

| Library | Where | Build types | iOS side | Phase |
| --- | --- | --- | --- | --- |
| Chucker (`com.github.chuckerteam.chucker:library`) | `:androidApp` `src/debug`, handed to the OkHttp engine through a `core:network` `androidMain` hook | `debugImplementation` only; `src/release` has an empty module of the same name. Not `library-no-op`: it still ships stub classes | none; Proxyman / Charles plus the Kermit network log at debug level (`kmp-network`) | 16 |
| `androidx.core:core-splashscreen` | `:androidApp` (`installSplashScreen` in `MainActivity`) | all | the launch screen of `iosApp` (`UILaunchScreen`) | 17 |
| `androidx.profileinstaller:profileinstaller` + the baseline-profile Gradle plugin, Macrobenchmark (`benchmark-macro-junit4`, with `uiautomator` and `androidx.test.ext:junit` to drive it) | `:androidApp` and a `:baselineprofile` test module | release (`profileinstaller`); the rest only in `:baselineprofile` | none: Kotlin/Native is compiled ahead of time | 21 |
| LeakCanary (`com.squareup.leakcanary:leakcanary-android`) | `:androidApp` `src/debug`, connected to `LeakWatch` in `core:common` | `debugImplementation` only | the leak tests, on both platforms ([ADR 0036](0036-memory-leaks.md)); Xcode's memory graph for what holds an object | 57 |
| Firebase Crashlytics (`com.google.firebase:firebase-crashlytics`, with the Gradle plugins `google-services` and `firebase-crashlytics`) | `:androidApp`, handed to `initKoin` as a `CrashReporter` | all, when the environment has its `google-services.json` | Firebase's Swift package in `iosApp` ([ADR 0051](0051-firebase-crashlytics.md)) | 84 |

Not listed, so still out: Flipper, Stetho, and any Android-only library inside shared modules.

## Consequences

- Good: the Android app gets standard tools without breaking the KMP-only rule for shared code.
- Good: release builds stay clean. Chucker isn't a release dependency at all, and the Verify step of Phase 16 checks the release dex for Chucker classes.
- Bad: a second place to look for dependencies. The table above is the list, and a new row needs a new ADR or an amendment of this one.