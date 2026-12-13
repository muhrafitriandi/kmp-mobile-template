package com.yandey.kmplate.convention.coverage

import com.yandey.kmplate.convention.model.CoverageLayer
import org.w3c.dom.Element
import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

/** Covered and missed lines of one package (or a whole layer) in the merged Kover XML report. */
data class LineCount(
    val covered: Int,
    val missed: Int,
) {
    val total: Int get() = covered + missed
    val percent: Double get() = if (total == 0) FULL_PERCENT else covered * FULL_PERCENT / total

    operator fun plus(other: LineCount) = LineCount(covered + other.covered, missed + other.missed)

    companion object {
        const val FULL_PERCENT = 100.0
        val NONE = LineCount(0, 0)
    }
}

/** One layer's line coverage against its floor (`null`: measured, not gated). */
data class LayerResult(
    val layer: CoverageLayer,
    val lines: LineCount,
) {
    val belowFloor: Boolean get() = layer.minLinePercent != null && lines.total > 0 && lines.percent < layer.minLinePercent
}

data class LayerReport(
    val layers: List<LayerResult>,
    val unclassifiedPackages: List<String>,
) {
    val passed: Boolean get() = unclassifiedPackages.isEmpty() && layers.none { it.belowFloor }

    fun render(): String = buildString {
        layers.forEach { result ->
            val (layer, lines) = result
            val floor = layer.minLinePercent?.let { "floor $it%" } ?: "not gated"
            val status = if (result.belowFloor) "  BELOW FLOOR" else ""
            appendLine("${layer.name}: ${"%.1f".format(Locale.ROOT, lines.percent)}% (${lines.covered}/${lines.total} lines), $floor$status")
        }
        unclassifiedPackages.forEach { appendLine("unclassified package: $it") }
    }
}

/** Splits the merged report into the layers of `CoverageConfig.LAYERS` (`kmp-kover-setup`). */
object LayerCoverage {
    private const val PACKAGE = "package"
    private const val COUNTER = "counter"
    private const val LINE = "LINE"

    /** Line counts per package, dotted (`com.example.core.common`), from a Kover (JaCoCo-format) XML report. */
    fun parsePackages(report: File): Map<String, LineCount> {
        val factory = DocumentBuilderFactory.newInstance().apply {
            // The report names a JaCoCo DTD that isn't on the classpath; nothing in it is needed.
            setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false)
        }
        val packages = factory.newDocumentBuilder().parse(report).getElementsByTagName(PACKAGE)
        return (0 until packages.length).map { packages.item(it) as Element }.associate { element ->
            val counters = element.childNodes.let { nodes -> (0 until nodes.length).mapNotNull { nodes.item(it) as? Element } }
            val line = counters.firstOrNull { it.tagName == COUNTER && it.getAttribute("type") == LINE }
            element.getAttribute("name").replace('/', '.') to
                (line?.let { LineCount(it.getAttribute("covered").toInt(), it.getAttribute("missed").toInt()) } ?: LineCount.NONE)
        }
    }

    /** Each package goes to the first layer with a matching pattern; a package no layer matches is reported, never dropped. */
    fun evaluate(packages: Map<String, LineCount>, layers: List<CoverageLayer>): LayerReport {
        val assigned = packages.entries.groupBy { (name, _) -> layers.firstOrNull { layer -> layer.matches(name) } }
        val results = layers.map { layer -> LayerResult(layer, assigned[layer].orEmpty().fold(LineCount.NONE) { sum, entry -> sum + entry.value }) }
        return LayerReport(results, assigned[null].orEmpty().map { it.key }.sorted())
    }

    private fun CoverageLayer.matches(packageName: String): Boolean = packagePatterns.any { Regex(it).matches(packageName) }
}