package com.yandey.kmplate.convention

import com.yandey.kmplate.convention.model.CatalogAliases.Plugins
import com.yandey.kmplate.convention.model.FlakyTests
import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType
import org.gradle.testretry.TestRetryTaskExtension

/**
 * On CI only, a failed host test runs once more (ADR 0008). A test that passes on the retry doesn't fail the build, but
 * it stays in the JUnit XML with its first failure, and `scripts/flaky-tests.mjs` turns it into a warning on the PR.
 * Locally there is no retry: a developer always sees the real failure.
 */
internal fun Project.configureTestRetryOnCi() {
    if (providers.environmentVariable(FlakyTests.CI_ENVIRONMENT_VARIABLE).orNull.toBoolean().not()) return

    applyPlugins(Plugins.TEST_RETRY)
    tasks.withType<Test>().configureEach {
        extensions.configure<TestRetryTaskExtension> {
            maxRetries.set(FlakyTests.MAX_RETRIES)
            maxFailures.set(FlakyTests.MAX_FAILURES_TO_RETRY)
            failOnPassedAfterRetry.set(false)
        }
    }
}