package com.yandey.kmplate.core.common.storage

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class AppDirectoriesTest {
    private val directories = AppDirectories(files = "/var/mobile/Documents", cache = "/var/mobile/Caches")

    @Test
    fun aFileName_isResolvedInTheFilesDirectory_includingUnicode() {
        directories.file("app.db") shouldBe "/var/mobile/Documents/app.db"
        directories.file("réglages 🌙.json") shouldBe "/var/mobile/Documents/réglages 🌙.json"
    }

    @Test
    fun aPathOrABlankName_isRejected() {
        listOf("", "  ", "../app.db", "sub/app.db", "/app.db").forEach { name ->
            withClue("name=[$name]") { shouldThrow<IllegalArgumentException> { directories.file(name) } }
        }
    }
}