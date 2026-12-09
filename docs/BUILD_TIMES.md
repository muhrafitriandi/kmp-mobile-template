# Build times

The baseline the template is measured against. Re-measure after a big dependency upgrade (Kotlin, AGP, Compose, Gradle) or a
build-logic change, and replace the table. A number that got much worse is a bug to look into, not a new baseline.

## How to measure

Same machine, nothing else building, daemons warm (one build before the first measurement). Each row is one run, timed
with `time` around `./gradlew <tasks> -q`:

| Case | Command |
| --- | --- |
| Clean, no build cache | `./gradlew clean`, then `./gradlew :androidApp:assembleDebug --no-build-cache` |
| Clean, build cache hit | `./gradlew clean`, then `./gradlew :androidApp:assembleDebug` |
| No change (configuration cache hit) | `./gradlew :androidApp:assembleDebug` again |
| Incremental, no ABI change | add a comment to `ArticleListScreen.kt`, `:androidApp:assembleDebug` |
| Incremental, ABI change in `core:common` | add a public function to `DataError.kt`, `:androidApp:assembleDebug` |
| Full quality gate, nothing reused | `./gradlew check --rerun-tasks --no-build-cache` |
| Full quality gate, no change | `./gradlew check` again |

## Baseline (2026-12-09, from `main`)

Measured on `main` at e686f28 plus the one-line ktlint fix (KMP-2402). Linux container, 4 cores (Intel Xeon 2.1 GHz),
15 GB RAM, JDK 21, Gradle 9.9.3, Kotlin 2.4.21, AGP 9.5.3, `dev` flavor.

| Case | Time | 2026-12-08 |
| --- | --- | --- |
| Clean, no build cache | 28 s | 56 s |
| Clean, build cache hit | 2.5 s | 3 s |
| No change (configuration cache hit) | 1.3 s | 1 s |
| Incremental, no ABI change | 3.2 s | 3 s |
| Incremental, ABI change in `core:common` | 6.4 s | 7 s |
| Full quality gate, nothing reused | 193 s | 190 s |
| Full quality gate, no change | 3.8 s | 3 s |

The clean build without the build cache halved. `clean` removes the module outputs but not Gradle's transform caches
under `~/.gradle`. This container had built the project before the first measurement, and the 2026-12-08 number
probably included transforms that are now reused. The full quality gate, which reruns every task, is unchanged,
so the build itself did not get faster. Compare rows from the same column only.

### CI (GitHub-hosted runners)

| Job | Time | Source |
| --- | --- | --- |
| `ci` (`check` + debug build), warm Gradle cache | 4–7 min | the last `ci.yml` runs on `main` |
| iOS: simulator tests of every module | 41 min | `ios.yml` run 48030494752 |
| iOS: Xcode build of `KMPlate Dev` | 3 min | same run |
| iOS: booting the simulator | 2.5 min | same run |

Kotlin/Native linking takes most of the iOS time. Each module links its own test binary, and the first link also builds the
per-library caches.

### Kotlin/Native cache experiment (KMP-2105)

Same workflow on a branch with `kotlin.native.cacheKind=none` (no per-library caches):

| Step | Default (`static` caches) | `cacheKind=none` |
| --- | --- | --- |
| Simulator tests of every module | 2447 s (run 48030494752) | 2404 s (run 48041573119) |
| Xcode build of `KMPlate Dev` (debug framework link included) | 3 min | 3 min 8 s |

The 2 % difference is within the run-to-run noise of a hosted macOS runner, so the default stays and the experiment
branch was not merged. The caches pay off locally, where `~/.konan` persists between builds. On CI the cost is the
number of test binaries (one per module), not the cache. If iOS CI time becomes a problem, run fewer modules' iOS tests
on PRs rather than tuning the compiler.

## What keeps it fast

- The configuration cache and the build cache are on (`gradle.properties`), and `org.gradle.parallel` too.
- Convention plugins in an included build (`build-logic`), so a build-logic change recompiles one project, not every build script.
