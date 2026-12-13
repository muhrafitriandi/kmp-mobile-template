package com.yandey.kmplate.core.designsystem.catalog

import androidx.compose.ui.unit.Dp
import com.yandey.kmplate.core.designsystem.component.ComponentSize
import com.yandey.kmplate.core.designsystem.theme.AppTypography
import com.yandey.kmplate.core.designsystem.theme.LightColors
import com.yandey.kmplate.core.testing.designsystem.SpecFiles
import com.yandey.kmplate.core.testing.designsystem.float
import com.yandey.kmplate.core.testing.designsystem.obj
import com.yandey.kmplate.core.testing.designsystem.role
import com.yandey.kmplate.core.testing.designsystem.string
import io.kotest.assertions.assertSoftly
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test

/** The catalog's tokens (`spec.tokens` of its components) against its code. The kit's are checked in core:designsystem. */
class TokensParityTest {
    @Test
    fun stepperSizes_matchTheSpec() {
        val steppers = SpecFiles.component("QuantityStepper").obj("tokens").obj("sizes")
        assertSoftly {
            ComponentSize.entries.forEach { size ->
                val spec = steppers.obj(size.name)
                val tokens = size.stepperTokens
                withClue("QuantityStepper $size") {
                    listOf(tokens.height, tokens.iconSize, tokens.valueWidth).map(Dp::value) shouldBe listOf("height", "icon", "width").map(spec::float)
                    tokens.textStyle(AppTypography) shouldBe AppTypography.role(spec.string("text"))
                }
            }
        }
    }

    @Test
    fun fileTypeTints_matchTheSpec() {
        val types = SpecFiles.component("FileAttachment").obj("tokens").obj("types")
        assertSoftly {
            types.keys.forEach { extension ->
                val role = types.getValue(extension).jsonArray[1].jsonPrimitive.content
                withClue("FileAttachment .$extension") { fileKind("file.$extension").tint(LightColors) shouldBe LightColors.role(role) }
            }
        }
    }
}