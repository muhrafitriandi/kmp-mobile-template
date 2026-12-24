package com.yandey.kmplate.convention.coverage

import com.yandey.kmplate.convention.model.CoverageConfig
import com.yandey.kmplate.convention.model.CoverageLayer
import kotlin.io.path.createTempFile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LayerCoverageTest {
    private val layers = listOf(
        CoverageLayer("validation", 90, listOf("""app\.core\.validation(\..*)?""")),
        CoverageLayer("core", 80, listOf("""app\.core(\..*)?""")),
        CoverageLayer("ui", null, listOf("""app\.ui(\..*)?""")),
    )

    @Test
    fun `a package counts for the first matching layer only`() {
        val report = LayerCoverage.evaluate(mapOf("app.core.validation" to LineCount(9, 1), "app.core.result" to LineCount(8, 2)), layers)
        assertEquals(LineCount(9, 1), report.layers.single { it.layer.name == "validation" }.lines)
        assertEquals(LineCount(8, 2), report.layers.single { it.layer.name == "core" }.lines)
        assertTrue(report.passed)
    }

    @Test
    fun `a layer below its floor fails, an ungated or empty layer never does`() {
        val below = LayerCoverage.evaluate(mapOf("app.core.result" to LineCount(79, 21), "app.ui.theme" to LineCount(0, 100)), layers)
        assertFalse(below.passed)
        assertTrue(below.render().contains("core: 79.0% (79/100 lines), floor 80%  BELOW FLOOR"))
        assertTrue(below.render().contains("ui: 0.0% (0/100 lines), not gated"))
        assertTrue(LayerCoverage.evaluate(mapOf("app.core.result" to LineCount(80, 20)), layers).passed)
    }

    @Test
    fun `a package that no layer owns fails`() {
        val report = LayerCoverage.evaluate(mapOf("app.newlayer" to LineCount(10, 0)), layers)
        assertEquals(listOf("app.newlayer"), report.unclassifiedPackages)
        assertFalse(report.passed)
    }

    @Test
    fun `the XML report is read per package, with slashes turned into dots`() {
        val xml = createTempFile(suffix = ".xml").toFile().apply {
            writeText(
                """
                <?xml version="1.0" encoding="UTF-8"?><!DOCTYPE report PUBLIC "-//JACOCO//DTD Report 1.1//EN" "report.dtd">
                <report name="merged"><package name="app/core/result"><class name="app/core/result/Result">
                <counter type="LINE" missed="5" covered="50"/></class>
                <counter type="INSTRUCTION" missed="1" covered="2"/><counter type="LINE" missed="3" covered="30"/></package></report>
                """.trimIndent(),
            )
        }
        assertEquals(mapOf("app.core.result" to LineCount(30, 3)), LayerCoverage.parsePackages(xml))
        xml.delete()
    }

    @Test
    fun `the project's layers place the template's packages where the coverage skill says`() {
        val base = "com.yandey.kmplate"
        val expected = mapOf(
            "$base.core.common.validation" to "validation",
            "$base.core.presentation.form" to "validation",
            "$base.feature.orders.domain.validation" to "validation",
            "$base.domain.account.validation" to "validation",
            "$base.feature.orders.domain.usecase" to "domain",
            "$base.domain.account" to "domain",
            "$base.feature.orders.data.remote" to "data",
            "$base.core.network.envelope" to "data",
            "$base.feature.orders.presentation.list" to "presentation",
            "$base.core.presentation.mvi" to "presentation",
            "$base.core.navigation.deeplink" to "presentation",
            "$base.error" to "presentation",
            "$base.core.designsystem.theme" to "ui glue",
            "$base" to "ui glue",
            "$base.di" to "ui glue",
            "$base.startup" to "ui glue",
            "$base.core.common.result" to "core",
            "$base.core.analytics" to "core",
        )
        val report = LayerCoverage.evaluate(expected.keys.associateWith { LineCount(1, 0) }, CoverageConfig.LAYERS)
        assertEquals(emptyList(), report.unclassifiedPackages)
        expected.forEach { (packageName, layer) ->
            val single = LayerCoverage.evaluate(mapOf(packageName to LineCount(1, 0)), CoverageConfig.LAYERS)
            assertEquals(1, single.layers.single { it.layer.name == layer }.lines.total, packageName)
        }
        assertEquals(listOf("$base.something"), LayerCoverage.evaluate(mapOf("$base.something" to LineCount(1, 0)), CoverageConfig.LAYERS).unclassifiedPackages)
    }
}