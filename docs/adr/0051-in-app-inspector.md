# 0051. An in-app network inspector on both platforms: Inspectra

- Status: Proposed
- Date: 2027-01-02
- Decided by: a trial on a branch, before any decision

## Context and problem statement

An Android debug build shows its API calls in Chucker (ADR 0006). iOS has nothing in the app, only a proxy or the log, and neither platform can answer a request with a made-up response. `kmp-network` asks for an ADR before a multiplatform inspector is added.

## Considered options

1. **Stay as it is:** Chucker on Android, a proxy on iOS.
2. **[Inspectra](https://github.com/muhrafitriandi/inspectra-kmp)** (`io.github.muhrafitriandi.inspectra`) on both platforms, next to Chucker or in its place. It is written by this template's owner and is an early version (`0.1.0-alpha01`).

## Decision

Option 2, next to Chucker for now.

1. **Debug builds get `inspectra-ktor`, release builds `inspectra-ktor-no-op`,** which has the same `inspect()` function, doing nothing. Android picks by build type in `:androidApp`. iOS picks in `:composeApp` from Xcode's `CONFIGURATION`, and a build outside Xcode gets the empty one.
2. **One call per platform,** after Koin has started: `KmplateApplication.onCreate` and `initKoin` in `iosMain`. `commonMain` doesn't know the library.
3. **The app's one `HttpClient` is inspected,** not `MediaHttpClient`: pictures would push the API calls out of the list.
4. **`X-Client-Id` is redacted** on top of the library's own list (`Authorization`, cookies and the like). Keep it in step with `sanitizeHeader` in `core:network` and with Chucker's list.

ADR 0006 refused Chucker's own empty library, because it still ships stub classes. Inspectra's is one function, and R8 removes it: `store-check.py` finds nothing of Inspectra in `androidApp-dev-release.apk`, and `mapping.txt` doesn't name it. iOS needs the empty library anyway, because it has no source set per build type.

## Consequences

- Good: the same tool on Android and iOS, and a mocked answer without a proxy or a backend.
- Good: no user data stays on the device. Calls and mocks live in memory and end with the process; only the place of the floating button is saved, in debug builds. So no `UserDataStore` is needed (ADR 0042).
- Bad: an Android debug build records each API call twice until Chucker or Inspectra goes.
- Bad: an early version of a library with one maintainer. It is out again by removing two calls and three dependency lines.
- Open: it hasn't been opened on a phone in this app yet, on Android or iOS.
