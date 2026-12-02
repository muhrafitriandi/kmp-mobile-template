package com.yandey.kmplate.convention.ios

import com.yandey.kmplate.convention.model.AppEnvironment
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class IosEnvironmentConfigsTest {
    private val configs = IosEnvironmentConfigs.all(applicationId = "com.yandey.kmplate", appName = "KMPlate")

    private fun setting(file: String, name: String): String = configs.getValue(file).lines()
        .single { it.startsWith("$name = ") }
        .removePrefix("$name = ")

    @Test
    fun `one file per environment, named like the Xcode configurations`() {
        assertEquals(setOf("Dev.xcconfig", "QA.xcconfig", "Prod.xcconfig"), configs.keys)
    }

    @Test
    fun `identity matches the Android app of the same environment`() {
        assertEquals("com.yandey.kmplate.dev", setting("Dev.xcconfig", "APP_BUNDLE_ID"))
        assertEquals("KMPlate Dev", setting("Dev.xcconfig", "APP_DISPLAY_NAME"))
        assertEquals("com.yandey.kmplate.qa", setting("QA.xcconfig", "APP_BUNDLE_ID"))
        assertEquals("KMPlate QA", setting("QA.xcconfig", "APP_DISPLAY_NAME"))
        assertEquals("com.yandey.kmplate", setting("Prod.xcconfig", "APP_BUNDLE_ID"))
        assertEquals("KMPlate", setting("Prod.xcconfig", "APP_DISPLAY_NAME"))
    }

    @Test
    fun `every file passes a key Gradle accepts, and includes the shared config`() {
        AppEnvironment.entries.forEach { environment ->
            val file = IosEnvironmentConfigs.fileName(environment)
            assertEquals(environment, AppEnvironment.parse(setting(file, "KMPLATE_ENVIRONMENT")))
            assertTrue(configs.getValue(file).contains("#include \"Config.xcconfig\""), file)
        }
    }

    @Test
    fun `an unknown or wrongly cased environment fails with the allowed keys`() {
        listOf("staging", "QA", "", " dev").forEach { value ->
            val error = assertFailsWith<org.gradle.api.GradleException> { AppEnvironment.parse(value) }
            assertTrue(error.message.orEmpty().contains("dev, qa, prod"), error.message)
        }
        assertEquals(AppEnvironment.DEFAULT, AppEnvironment.parse(null))
    }
}