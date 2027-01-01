package com.yandey.kmplate.convention.dependency

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DependencyRulesTest {
    private fun violations(
        from: String,
        vararg to: String,
        configuration: String = MAIN,
    ) = DependencyRules.violations(from, to.map { DeclaredDependency(configuration, it) })

    private fun assertAllowed(
        from: String,
        vararg to: String,
        configuration: String = MAIN,
    ) = assertEquals(emptyList(), violations(from, *to, configuration = configuration), "$from → ${to.toList()} ($configuration)")

    private fun assertForbidden(
        from: String,
        to: String,
        configuration: String = MAIN,
    ) = assertEquals(1, violations(from, to, configuration = configuration).size, "$from → $to ($configuration) must be forbidden")

    @Test
    fun `feature domain sees only core common and shared domains`() {
        assertAllowed(":feature:auth:domain", ":core:common", ":domain:user")
        listOf(":core:network", ":core:database", ":core:presentation", ":feature:auth:data", ":feature:auth:presentation", ":data:user")
            .forEach { assertForbidden(":feature:auth:domain", it) }
    }

    @Test
    fun `feature data sees its own domain, shared modules and the data cores`() {
        val allowed = listOf(":feature:auth:domain", ":domain:user", ":data:user") +
            listOf(":core:common", ":core:network", ":core:database", ":core:datastore", ":core:security", ":core:observability")
        assertAllowed(":feature:auth:data", *allowed.toTypedArray())
        listOf(":feature:articles:domain", ":feature:articles:data", ":feature:auth:presentation", ":core:presentation", ":core:navigation")
            .forEach { assertForbidden(":feature:auth:data", it) }
    }

    @Test
    fun `feature presentation never sees data or the data cores`() {
        val allowed = listOf(":feature:auth:domain", ":domain:user") +
            listOf(":core:common", ":core:navigation", ":core:presentation", ":core:designsystem", ":core:observability")
        assertAllowed(":feature:auth:presentation", *allowed.toTypedArray())
        listOf(":feature:auth:data", ":data:user", ":core:network", ":core:database", ":core:datastore", ":feature:articles:presentation")
            .forEach { assertForbidden(":feature:auth:presentation", it) }
    }

    @Test
    fun `feature testing sees its own domain and the common cores`() {
        assertAllowed(":feature:auth:testing", ":feature:auth:domain", ":core:common", ":core:testing")
        listOf(":feature:auth:data", ":feature:articles:domain").forEach { assertForbidden(":feature:auth:testing", it) }
    }

    @Test
    fun `shared modules follow the feature rules`() {
        assertAllowed(":domain:user", ":core:common", ":domain:session")
        assertForbidden(":domain:user", ":core:network")
        assertAllowed(":data:user", ":domain:user", ":data:session", ":core:network")
        assertForbidden(":data:user", ":domain:session")
        assertForbidden(":data:user", ":core:presentation")
    }

    @Test
    fun `cores depend only on core common, presentation also on designsystem, core testing on the boundaries`() {
        assertAllowed(":core:network", ":core:common")
        assertForbidden(":core:network", ":core:database")
        assertForbidden(":core:common", ":core:network")
        assertAllowed(":core:navigation", ":core:common")
        assertForbidden(":core:navigation", ":core:presentation")
        assertForbidden(":core:navigation", ":core:designsystem")
        assertAllowed(":core:presentation", ":core:common", ":core:designsystem")
        assertForbidden(":core:presentation", ":core:navigation")
        assertForbidden(":core:presentation", ":core:network")
        assertAllowed(":core:designsystem", ":core:common")
        assertForbidden(":core:designsystem", ":core:presentation")
        assertForbidden(":core:designsystem", ":core:navigation")
        assertAllowed(":core:testing", ":core:common", ":core:network", ":core:database", ":core:presentation", ":core:navigation")
        assertForbidden(":core:testing", ":core:security")
        listOf(":feature:auth:domain", ":domain:user", ":composeApp").forEach { assertForbidden(":core:common", it) }
    }

    @Test
    fun `the app wires everything except androidApp, and androidApp only sees the app`() {
        assertAllowed(":composeApp", ":core:network", ":feature:auth:data", ":feature:auth:presentation", ":domain:user", ":data:user")
        assertForbidden(":composeApp", ":androidApp")
        assertAllowed(":androidApp", ":composeApp")
        assertForbidden(":androidApp", ":core:common")
    }

    @Test
    fun `only androidApp sees the baseline-profile module, which sees only the app it tests`() {
        assertAllowed(":androidApp", ":baselineprofile", configuration = "baselineProfile")
        assertForbidden(":composeApp", ":baselineprofile")
        assertForbidden(":feature:auth:presentation", ":baselineprofile")
        assertAllowed(":baselineprofile", ":androidApp", configuration = "testedApks")
        assertForbidden(":baselineprofile", ":composeApp")
        assertForbidden(":baselineprofile", ":core:common")
    }

    @Test
    fun `test-only modules are allowed from any test configuration and from nowhere else`() {
        listOf("commonTestImplementation", "androidHostTestImplementation", "androidDeviceTestImplementation", "iosTestImplementation", "testImplementation")
            .forEach { assertAllowed(":core:common", ":core:testing", ":feature:auth:testing", configuration = it) }
        assertForbidden(":core:network", ":core:testing", configuration = "commonMainImplementation")
        assertForbidden(":feature:auth:presentation", ":feature:auth:testing", configuration = "commonMainApi")
    }

    @Test
    fun `test configurations still follow the matrix for production modules`() {
        assertForbidden(":feature:auth:domain", ":core:network", configuration = "commonTestImplementation")
    }

    @Test
    fun `unknown paths fail instead of passing silently`() {
        assertTrue(violations(":tools:generator", ":core:common").single().contains("unknown module path"))
        assertTrue(violations(":core:common", ":lib:legacy").single().contains("unknown module path"))
        assertTrue(violations(":feature:auth:ui", ":core:common").single().contains("unknown module path"))
    }

    @Test
    fun `every violation is reported at once, duplicates once`() {
        val result = DependencyRules.violations(
            ":core:common",
            listOf(
                DeclaredDependency(MAIN, ":core:network"),
                DeclaredDependency(MAIN, ":core:network"),
                DeclaredDependency("commonMainApi", ":core:database"),
            ),
        )
        assertEquals(2, result.size, result.toString())
    }

    @Test
    fun `a module may list itself, as KMP tooling sometimes does`() {
        assertAllowed(":core:common", ":core:common")
    }

    private companion object {
        const val MAIN = "commonMainImplementation"
    }

    @Test
    fun `core background is a data capability`() {
        assertAllowed(":feature:auth:data", ":core:background")
        assertForbidden(":feature:auth:presentation", ":core:background")
        assertForbidden(":domain:user", ":core:background")
        assertAllowed(":composeApp", ":core:background")
        assertAllowed(":core:background", ":core:common", ":core:observability", ":core:datastore")
        listOf(":core:network", ":core:database", ":core:presentation", ":core:security").forEach { assertForbidden(":core:background", it) }
        assertAllowed(":core:testing", ":core:background")
        // One-way: no other core module may use core:observability.
        assertForbidden(":core:network", ":core:observability")
    }

    @Test
    fun `core platform is a presentation capability`() {
        assertAllowed(":feature:auth:presentation", ":core:platform")
        assertForbidden(":feature:auth:data", ":core:platform")
        assertAllowed(":core:platform", ":core:common", ":core:datastore")
        assertForbidden(":core:platform", ":core:network")
    }

    @Test
    fun `core webview is a presentation capability`() {
        assertAllowed(":feature:auth:presentation", ":core:webview")
        assertForbidden(":feature:auth:data", ":core:webview")
        assertAllowed(":core:webview", ":core:common")
        assertForbidden(":core:webview", ":core:network")
    }

    @Test
    fun `core notification is a presentation capability`() {
        assertAllowed(":feature:auth:presentation", ":core:notification")
        assertForbidden(":feature:auth:data", ":core:notification")
        assertAllowed(":core:notification", ":core:common", ":core:background")
        assertAllowed(":core:testing", ":core:notification")
        assertForbidden(":core:notification", ":core:network")
    }

    @Test
    fun `core unlock is a presentation capability`() {
        assertAllowed(":feature:auth:presentation", ":core:unlock")
        assertForbidden(":feature:auth:data", ":core:unlock")
        assertForbidden(":core:unlock", ":core:security")
    }
}