# 0008. Flaky tests: one retry on CI, quarantine with an issue

- Status: Proposed
- Date: 2026-12-08

## Context and problem statement

A flaky test fails some runs and passes others without any code change. Left alone, it teaches everyone to press "re-run" and to ignore red builds. Deleted or silently ignored, it stops protecting the code it was written for. Kotlin Multiplatform tests run in three places: host JVM tests (`androidHostTest`, `:architecture-test`), Android device tests and iOS simulator tests. Only the host JVM tests are Gradle `Test` tasks.

## Decision

1. **Retry once, on CI only, and report it.** The Gradle [test-retry](https://github.com/gradle/test-retry-gradle-plugin) plugin (`org.gradle.test-retry`, a Gradle build plugin, not a library in the app) is applied by `kmp.library` only when the `CI` environment variable is `true`. It is configured with:
   - one retry (`FlakyTests.MAX_RETRIES`);
   - no retries at all when a task has more than five failures (a real break);
   - `failOnPassedAfterRetry = false`.

   `scripts/flaky-tests.mjs` (run by `ci.yml` on every build) turns each test that failed and then passed into a warning annotation on the PR. Locally there is no retry: a developer always sees the real failure.
2. **Quarantine with an issue.** A test that is flaky and can't be fixed right away gets `@Ignore` with `// Quarantined: <issue URL>` on the line above. `CodingRulesTest.ignoredTests_areQuarantined_withAnIssue` (Konsist) fails on any `@Ignore` without that line. The issue tracks the fix; closing it means removing the `@Ignore`.
3. **Device and simulator tests have no automatic retry.** A failed job is re-run by hand, at most once. A test that fails twice is investigated, or quarantined as in 2.
4. **Never** retry in a loop inside the test, raise timeouts until it passes, or delete the test.

## Consequences

- Good: one unlucky run no longer blocks a PR, and the flaky test is still visible on it.
- Good: an `@Ignore` can't be added without a trail.
- Bad: on CI, a test that fails consistently runs twice before the build fails (a few seconds for host tests).
- Bad: a new build plugin, `org.gradle.test-retry`, in the catalog and in `build-logic`.
