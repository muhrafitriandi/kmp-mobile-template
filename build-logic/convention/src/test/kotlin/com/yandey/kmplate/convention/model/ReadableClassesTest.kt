package com.yandey.kmplate.convention.model

import kotlin.test.Test
import kotlin.test.assertEquals

class ReadableClassesTest {
    private val mapping = """
        # compiler: R8
        androidx.work.Worker -> androidx.work.Worker:
        com.example.app.Article -> a1:
            java.lang.String title -> a
            # {"id":"sourceFile","fileName":"Article.kt"}
        com.example.app.MainActivity -> com.example.app.MainActivity:
            1:1:void onCreate(android.os.Bundle):12:12 -> onCreate
        com.example.app.route.Home -> com.example.app.route.Home:
        com.example.application.Other -> com.example.application.Other:
    """.trimIndent()

    private fun find(vararg allowed: String) = ReadableClasses.find(mapping.lineSequence(), "com.example.app", allowed.toList())

    @Test
    fun onlyTheAppsOwnClassesThatKeptTheirName_areFound() {
        assertEquals(listOf("com.example.app.MainActivity", "com.example.app.route.Home"), find())
    }

    @Test
    fun aClassWithAReason_isAllowed_andAStarStandsForAnyText() {
        assertEquals(emptyList(), find("# Android starts it by name", "com.example.app.MainActivity # the manifest", "", "com.example.app.route.*"))
        assertEquals(listOf("com.example.app.route.Home"), find("com.example.app.*Activity"))
    }

    @Test
    fun aPatternWithoutAStar_allowsOnlyThatClass() {
        assertEquals(listOf("com.example.app.MainActivity", "com.example.app.route.Home"), find("com.example.app.Main", "com.example.app.route", "comXexample.app.MainActivity"))
    }
}