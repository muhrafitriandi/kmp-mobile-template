package com.yandey.kmplate.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.yandey.kmplate.core.designsystem.theme.DarkColors
import com.yandey.kmplate.core.designsystem.theme.LightColors
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import java.io.File
import kotlin.test.Test

/**
 * The platform launch screens show the app background before Compose draws: Android `splash_background`
 * (`androidApp/src/main/res/values[-night]/colors.xml`) and iOS `LaunchBackground` (asset catalog). Both must equal the
 * theme's `background`, light and dark, or the start-up flashes a second color.
 */
class SplashColorsParityTest {
    @Test
    fun androidSplash_matchesTheThemeBackground() {
        withClue("values/colors.xml") { androidSplash("values") shouldBe LightColors.background.hex() }
        withClue("values-night/colors.xml") { androidSplash("values-night") shouldBe DarkColors.background.hex() }
    }

    @Test
    fun iosLaunchScreen_matchesTheThemeBackground() {
        val colors = Json.parseToJsonElement(repoFile(IOS_LAUNCH_COLOR).readText()).jsonObject.getValue("colors").jsonArray.map { it.jsonObject }
        val (dark, light) = colors.partition { "appearances" in it }
        withClue("light") { light.single().hex() shouldBe LightColors.background.hex() }
        withClue("dark") { dark.single().hex() shouldBe DarkColors.background.hex() }
    }

    private fun androidSplash(valuesDir: String): String = SPLASH_COLOR.find(repoFile("androidApp/src/main/res/$valuesDir/colors.xml").readText())?.groupValues?.get(1)?.uppercase()
        ?: error("no splash_background in $valuesDir/colors.xml")

    private fun kotlinx.serialization.json.JsonObject.hex(): String {
        val components = getValue("color").jsonObject.getValue("components").jsonObject
        return "#" + listOf("red", "green", "blue").joinToString("") { components.getValue(it).toString().trim('"').removePrefix("0x").uppercase() }
    }

    private fun Color.hex(): String = "#%06X".format(toArgb() and RGB_MASK)

    private fun repoFile(path: String): File = generateSequence(File("").absoluteFile) { it.parentFile }.map { File(it, path) }.firstOrNull { it.isFile }
        ?: error("$path not found above ${File("").absolutePath}")

    private companion object {
        const val IOS_LAUNCH_COLOR = "iosApp/iosApp/Assets.xcassets/LaunchBackground.colorset/Contents.json"
        const val RGB_MASK = 0xFFFFFF
        val SPLASH_COLOR = Regex("""<color name="splash_background">(#[0-9A-Fa-f]{6})</color>""")
    }
}