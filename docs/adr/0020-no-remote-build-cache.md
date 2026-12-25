# 0020. No remote Gradle build cache: the CI cache is not the bottleneck

- Status: Proposed
- Date: 2026-12-14

## Context and problem statement

Phase 33 asks whether a remote Gradle build cache (a cache node or Develocity that every CI job and developer machine reads and writes) would make CI faster. A remote cache costs a server to run and secure, a credential for every writer, and a decision about who may write. It is worth that only if the jobs spend their time on work that another job already did and could not reuse.

CI already shares outputs through GitHub's cache: `gradle/actions/setup-gradle` (its MIT `basic` cache provider, a wrapper over `actions/cache`) saves the Gradle user home (dependencies, transforms, the local build cache, configuration-cache inputs) from `main`, and every PR job restores it read-only. `ios.yml` also caches `~/.konan` (the Kotlin/Native toolchain).

## Measurements (2026-12-14)

| Job | Restoring the caches | Building and testing | Source |
| --- | --- | --- | --- |
| `ci` on a PR | 13–20 s (`setup-gradle`) | 139 s (`check` + debug build) | run 49351385869 |
| `ci` on `main` (writes the cache) | 18 s, plus 32 s to save | 264 s | run 49343720924 |
| `ios`, every module | 15 s (`setup-gradle`) + 26 s (`~/.konan`) | 20.5 min simulator tests, 3 min Xcode build | run 49131144566 |

- The median successful `ci` run on a PR takes 290 s (the last 60 runs, 100–649 s). Restoring the caches is under 10 % of it.
- A PR's `check` takes about half the time of the same work on `main`, so the restored local build cache already serves most task outputs.
- The iOS jobs already restore `main`'s Gradle cache and `~/.konan`, and still spend about 20 minutes in the simulator tests when every module runs: Kotlin/Native compiling and linking one test binary per module, then running it. The K/N per-library caches made no difference on CI either (KMP-2105, `docs/BUILD_TIMES.md`). What cut that time was running fewer modules: a PR that changes one feature spent 7.3 min in the simulator tests (run 49351834770), against 22.8 min for every module the same day (nightly run 49347835347).

## Decision

1. No remote build cache. The local build cache stays on (`org.gradle.caching=true`), and CI keeps sharing it through `setup-gradle`, written only from `main`.
2. CI time is cut where it is spent: the device workflows test only the modules a PR affects (KMP-3301, KMP-3302).
3. Revisit when a measurement shows restoring or rebuilding cacheable work taking a large share of a job: for example, `ci` on PRs regularly much slower than on `main` with no source reason, or a team large enough that developers keep rebuilding the same `main`.

## Consequences

- Nothing new to host, secure or pay for, and no cache credential in CI.
- A developer's first build after pulling `main` still builds locally; the local build cache and the configuration cache keep later builds fast.
- A future remote cache needs a new ADR that supersedes this one, with the measurement that justifies it.

## Update (2026-12-24, KMP-5401)

The decision stands: no remote cache, and only `main` writes. How the Gradle user home is saved and restored changed, because Maven Central refused downloads (HTTP 429) and failed jobs for no reason in the code:

- `setup-gradle`'s `basic` provider looks up one exact key, a hash of the build files. A pull request that changes any of them found nothing and downloaded every dependency, in each of its jobs at the same time (run 51642145517). `.github/actions/setup-gradle` now uses `actions/cache` itself, with a fallback to `main`'s last entry, so such a pull request downloads only what it adds.
- Any job on `main` could save the entry, and the first one to finish did, with only what it had needed. Now one job per operating system saves it: `ci` on Linux, `ios` on macOS.
- Gradle asks a refusing server three times within 3 seconds. On CI it now asks seven times over about a minute. This is not a test retry ([ADR 0008](0008-flaky-tests-retry-on-ci-and-quarantine.md)): no test runs twice, and a server that keeps refusing still fails the build. The two properties are Gradle internals, so check them when Gradle is upgraded.

## Update (2026-12-25, KMP-5403)

The cache can only help with libraries `main` already has. A pull request that adds one was still refused by Maven Central, for longer than the minute Gradle waits (LeakCanary, runs 51734611711, 51738828595 and 51739246980).

- **On CI, Maven Central is replaced by [Google's public mirror](https://storage-download.googleapis.com/maven-central/index.html) of it** (owner decision). `.github/actions/setup-gradle` installs an init script that changes the URL for every build of a job, `build-logic` and release builds included. Maven Central itself is asked last, for a release the mirror doesn't have yet.
- The project's own repositories don't change, so a developer's build still uses Maven Central.
- The cost: CI trusts Google's copy as well. Google already serves the Android libraries of every build.
- To go back, delete the init script and its step.
