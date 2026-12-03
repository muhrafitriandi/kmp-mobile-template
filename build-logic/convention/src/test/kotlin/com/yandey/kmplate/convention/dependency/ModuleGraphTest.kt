package com.yandey.kmplate.convention.dependency

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ModuleGraphTest {
    @Test
    fun `test configurations are not part of the graph`() {
        assertTrue(ModuleGraph.isMainConfiguration("commonMainImplementation"))
        assertTrue(ModuleGraph.isMainConfiguration("implementation"))
        listOf("commonTestImplementation", "androidHostTestImplementation", "androidDeviceTestImplementation", "testImplementation")
            .forEach { assertFalse(ModuleGraph.isMainConfiguration(it), it) }
    }

    @Test
    fun `edges round-trip through the edge file format and drop duplicates and blank lines`() {
        val edges = setOf(Edge(":feature:articles:data", ":core:network"), Edge(":androidApp", ":composeApp"))
        val lines = edges.map(Edge::toString) + edges.first().toString() + "  "
        assertEquals(edges, ModuleGraph.parseEdges(lines))
    }

    @Test
    fun `mermaid output is sorted, so the same graph always renders the same text`() {
        val edges = setOf(Edge(":core:network", ":core:common"), Edge(":androidApp", ":composeApp"), Edge(":composeApp", ":core:network"))
        val expected =
            """
            |```mermaid
            |graph TD
            |    androidApp[":androidApp"]
            |    composeApp[":composeApp"]
            |    core_common[":core:common"]
            |    core_network[":core:network"]
            |    androidApp --> composeApp
            |    composeApp --> core_network
            |    core_network --> core_common
            |```
            """.trimMargin()
        assertEquals(expected, ModuleGraph.mermaid(edges))
        assertEquals(expected, ModuleGraph.mermaid(edges.reversed().toSet()))
    }

    @Test
    fun `a module depending on itself is not drawn`() {
        val mermaid = ModuleGraph.mermaid(setOf(Edge(":core:common", ":core:common"), Edge(":core:network", ":core:common")))
        assertEquals(listOf("    core_network --> core_common"), mermaid.lines().filter { "-->" in it })
    }

    @Test
    fun `node ids stay valid Mermaid ids for dashed module names`() {
        val mermaid = ModuleGraph.mermaid(setOf(Edge(":architecture-test", ":core:common")))
        assertTrue("    architecture_test[\":architecture-test\"]" in mermaid.lines())
        assertTrue("    architecture_test --> core_common" in mermaid.lines())
    }

    @Test
    fun `only the text between the markers is replaced`() {
        val document = "intro\n<!-- s -->\nold\n<!-- e -->\noutro"
        assertEquals("intro\n<!-- s -->\nnew\n<!-- e -->\noutro", ModuleGraph.replaceBetweenMarkers(document, "<!-- s -->", "<!-- e -->", "new"))
    }

    @Test
    fun `missing or swapped markers fail instead of writing in the wrong place`() {
        assertFailsWith<IllegalArgumentException> { ModuleGraph.replaceBetweenMarkers("no markers", "<!-- s -->", "<!-- e -->", "x") }
        assertFailsWith<IllegalArgumentException> { ModuleGraph.replaceBetweenMarkers("<!-- e --> <!-- s -->", "<!-- s -->", "<!-- e -->", "x") }
    }
}