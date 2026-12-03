package com.yandey.kmplate.convention.dependency

/** The module dependency graph as Mermaid, kept in `docs/ARCHITECTURE.md` between two markers. Pure: unit-tested without Gradle. */
object ModuleGraph {
    /** One `from` → `to` edge (Gradle project paths) per line, in the files `checkModuleDependencies` writes. */
    const val EDGE_SEPARATOR = " -> "

    /** Test configurations (`commonTestImplementation`, `androidHostTest…`, `testImplementation`) are left out: the graph shows shipped code. */
    fun isMainConfiguration(configurationName: String): Boolean = !configurationName.contains(TEST, ignoreCase = true)

    fun parseEdges(lines: List<String>): Set<Edge> = lines.filter { it.isNotBlank() }.map { line ->
        val (from, to) = line.split(EDGE_SEPARATOR, limit = 2)
        Edge(from.trim(), to.trim())
    }.toSet()

    /**
     * A sorted, stable `graph TD`: the same build always renders the same text, so drift can be checked. Self-edges are
     * dropped: KMP source sets (`commonTest` → `commonMain`) show up as a module depending on itself.
     */
    fun mermaid(allEdges: Set<Edge>): String {
        val edges = allEdges.filterNot { it.from == it.to }
        val modules = edges.flatMap { listOf(it.from, it.to) }.toSortedSet()
        return buildString {
            appendLine("```mermaid")
            appendLine("graph TD")
            modules.forEach { appendLine("    ${nodeId(it)}[\"$it\"]") }
            edges.sortedWith(compareBy(Edge::from, Edge::to)).forEach { appendLine("    ${nodeId(it.from)} --> ${nodeId(it.to)}") }
            append("```")
        }
    }

    /** [document] with everything between [startMarker] and [endMarker] replaced by [content]. Fails when a marker is missing. */
    fun replaceBetweenMarkers(
        document: String,
        startMarker: String,
        endMarker: String,
        content: String,
    ): String {
        val start = document.indexOf(startMarker)
        val end = document.indexOf(endMarker)
        require(start >= 0 && end > start) { "Expected '$startMarker' followed by '$endMarker'." }
        return document.substring(0, start + startMarker.length) + "\n" + content + "\n" + document.substring(end)
    }

    private fun nodeId(path: String): String = path.removePrefix(":").replace(NON_ID_CHARACTERS, "_")

    private const val TEST = "test"
    private val NON_ID_CHARACTERS = Regex("[^A-Za-z0-9]")
}

data class Edge(
    val from: String,
    val to: String,
) {
    override fun toString(): String = from + ModuleGraph.EDGE_SEPARATOR + to
}