package com.yandey.kmplate.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Typography
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import com.yandey.kmplate.core.designsystem.component.ButtonStyle
import com.yandey.kmplate.core.designsystem.component.ComponentSize
import com.yandey.kmplate.core.designsystem.component.FloatingButtonSize
import com.yandey.kmplate.core.designsystem.component.IconButtonStyle
import com.yandey.kmplate.core.designsystem.component.IconButtonWidth
import com.yandey.kmplate.core.designsystem.component.PhoneCountry
import com.yandey.kmplate.core.designsystem.component.PresenceStatus
import com.yandey.kmplate.core.designsystem.component.StatusTone
import com.yandey.kmplate.core.designsystem.component.StyleColors
import com.yandey.kmplate.core.designsystem.component.TagSize
import com.yandey.kmplate.core.designsystem.component.ToneColors
import com.yandey.kmplate.core.designsystem.component.TopBarType
import com.yandey.kmplate.core.designsystem.component.avatarSize
import com.yandey.kmplate.core.designsystem.component.buttonTokens
import com.yandey.kmplate.core.designsystem.component.color
import com.yandey.kmplate.core.designsystem.component.colors
import com.yandey.kmplate.core.designsystem.component.fileKind
import com.yandey.kmplate.core.designsystem.component.iconButtonTokens
import com.yandey.kmplate.core.designsystem.component.sliderTrackHeight
import com.yandey.kmplate.core.designsystem.component.stepperTokens
import com.yandey.kmplate.core.designsystem.component.tint
import com.yandey.kmplate.core.designsystem.component.titleStyle
import com.yandey.kmplate.core.designsystem.component.tokens
import com.yandey.kmplate.core.designsystem.theme.AppTypography
import com.yandey.kmplate.core.designsystem.theme.DarkColors
import com.yandey.kmplate.core.designsystem.theme.DarkExtendedColors
import com.yandey.kmplate.core.designsystem.theme.ExtendedColors
import com.yandey.kmplate.core.designsystem.theme.LightColors
import com.yandey.kmplate.core.designsystem.theme.LightExtendedColors
import com.yandey.kmplate.core.designsystem.theme.ShapeTokens
import com.yandey.kmplate.core.designsystem.theme.Spacing
import io.kotest.assertions.assertSoftly
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test

/**
 * The Kotlin token tables equal the spec's: component sizes and style colors (spec.js `tokens`), typography
 * (spec.js `typography.roles`), spacing and corner radii (styles/tokens.css). A token edited on one side only fails here.
 */
class TokensParityTest {
    @Test
    fun textButtonSizes_matchTheSpec() {
        val sizes = SpecFiles.component("PillButton").obj("tokens").obj("sizes")
        assertSoftly {
            ComponentSize.entries.forEach { size ->
                val spec = sizes.obj(size.name)
                val tokens = size.buttonTokens
                withClue("PillButton $size") {
                    listOf(tokens.height, tokens.iconSize, tokens.padding, tokens.gap, tokens.boxRadius, tokens.pressedRadius).map(Dp::value) shouldBe
                        listOf("height", "iconSize", "padding", "gap", "boxRadius", "pressedRadius").map(spec::float)
                    tokens.textStyle(AppTypography) shouldBe AppTypography.role(spec.string("textStyle"))
                }
            }
        }
    }

    @Test
    fun iconButtonSizes_matchTheSpec() {
        val sizes = SpecFiles.component("CircleIconButton").obj("tokens").obj("sizes")
        assertSoftly {
            ComponentSize.entries.forEach { size ->
                val spec = sizes.obj(size.name)
                val tokens = size.iconButtonTokens
                withClue("CircleIconButton $size") {
                    listOf(tokens.height, tokens.iconSize, tokens.boxRadius).map(Dp::value) shouldBe listOf("height", "iconSize", "boxRadius").map(spec::float)
                    IconButtonWidth.entries.map { tokens.width(it).value } shouldBe IconButtonWidth.entries.map { spec.obj("widths").float(it.name) }
                }
            }
        }
    }

    @Test
    fun floatingButtonSizes_matchTheSpec() {
        val sizes = SpecFiles.component("FloatingButton").obj("tokens").obj("sizes")
        assertSoftly {
            FloatingButtonSize.entries.forEach { size ->
                withClue("FloatingButton $size") {
                    listOf(size.tokens.iconSize.value, size.tokens.radius.value) shouldBe listOf(sizes.obj(size.name).float("iconSize"), sizes.obj(size.name).float("radius"))
                }
            }
        }
    }

    @Test
    fun buttonStyleColors_useTheSpecRoles_inEveryToggleState() {
        val styles = SpecFiles.component("PillButton").obj("tokens").obj("styles")
        assertSoftly {
            listOf(LightColors, DarkColors).forEach { scheme ->
                ButtonStyle.entries.forEach { style ->
                    TOGGLE_STATES.forEach { checked ->
                        withClue("$style checked=$checked") { style.colors(scheme, checked) shouldBe scheme.expected(styles.obj(style.name), checked) }
                    }
                }
            }
        }
    }

    @Test
    fun iconButtonStyleColors_useTheSpecRoles_inEveryToggleState() {
        val styles = SpecFiles.component("CircleIconButton").obj("tokens").obj("styles")
        assertSoftly {
            listOf(LightColors, DarkColors).forEach { scheme ->
                IconButtonStyle.entries.forEach { style ->
                    TOGGLE_STATES.forEach { checked ->
                        withClue("$style checked=$checked") { style.colors(scheme, checked) shouldBe scheme.expected(styles.obj(style.name), checked) }
                    }
                }
            }
        }
    }

    @Test
    fun sliderTrackHeights_matchTheSpec() {
        val heights = SpecFiles.component("ValueSlider").obj("tokens").obj("trackHeights")
        assertSoftly {
            ComponentSize.entries.forEach { size -> withClue("slider track $size") { size.sliderTrackHeight.value shouldBe heights.float(size.name) } }
        }
    }

    @Test
    fun phoneCountries_matchTheSpec() {
        val countries = SpecFiles.spec.obj("countries")
        assertSoftly {
            PhoneCountry.entries.forEach { country ->
                val spec = countries.obj(country.name)
                withClue("PhoneCountry $country") { listOf(country.dialCode, country.flag, country.mask) shouldBe listOf("dialCode", "flag", "mask").map(spec::string) }
            }
        }
    }

    @Test
    fun typographyRoles_matchTheSpecScale() {
        val roles = SpecFiles.spec.obj("typography").obj("roles")
        assertSoftly {
            roles.keys.forEach { role ->
                val spec = roles.obj(role)
                val style = AppTypography.role(role)
                withClue(role) {
                    listOf(style.fontSize.value, style.lineHeight.value, style.letterSpacing.value) shouldBe
                        listOf(spec.float("size"), spec.float("lineHeight"), spec.float("tracking"))
                    style.fontWeight shouldBe WEIGHTS.getValue(spec.string("weight"))
                }
            }
        }
    }

    @Test
    fun spacing_matchesTokensCss() {
        val css = SpecFiles.cssPixels.filterKeys { it.startsWith(SPACE_PREFIX) }
        assertSoftly {
            css.forEach { (name, pixels) ->
                withClue(name) { Spacing.dp(name.removePrefix(SPACE_PREFIX).pascal()) shouldBe pixels }
            }
        }
    }

    @Test
    fun cornerRadii_matchTokensCss() {
        val css = SpecFiles.cssPixels.filterKeys { it.startsWith(SHAPE_PREFIX) && it != FULL_SHAPE }
        assertSoftly {
            css.forEach { (name, pixels) ->
                val shape = ShapeTokens.javaClass.getMethod("get" + name.removePrefix(SHAPE_PREFIX).pascal()).invoke(ShapeTokens)
                val radius = (shape as androidx.compose.foundation.shape.CornerBasedShape).topStart.toPx(Size(LARGE, LARGE), Density(1f))
                withClue(name) { radius shouldBe pixels }
            }
            // --md-shape-full (9999px) is "fully round": half the side.
            ShapeTokens.Full.topStart.toPx(Size(LARGE, LARGE), Density(1f)) shouldBe LARGE / 2
        }
    }

    private companion object {
        const val SPACE_PREFIX = "md-space-"
        const val SHAPE_PREFIX = "md-shape-"
        const val FULL_SHAPE = "md-shape-full"
        const val LARGE = 1000f
        val TOGGLE_STATES = listOf(null, true, false)
        val WEIGHTS = mapOf("regular" to FontWeight.W400, "medium" to FontWeight.W500, "semibold" to FontWeight.W600, "bold" to FontWeight.W700)
    }
}

/** Token tables of the status and top bar components: the StatusTone roles (InlineBanner `tokens.tones`) and TopBar title styles. */
class StatusAndBarTokensParityTest {
    @Test
    fun statusTones_useTheSpecRoles_inLightAndDark() {
        val tones = SpecFiles.component("InlineBanner").obj("tokens").obj("tones")
        assertSoftly {
            listOf(LightColors to LightExtendedColors, DarkColors to DarkExtendedColors).forEach { (scheme, extended) ->
                StatusTone.entries.forEach { tone ->
                    val spec = tones.obj(tone.name)
                    val role = { key: String -> scheme.role(spec.string(key), extended) }
                    val expected = ToneColors(role("color"), role("on"), role("container"), role("onContainer"), role("accent"))
                    withClue("StatusTone $tone") { tone.colors(scheme, extended) shouldBe expected }
                }
            }
        }
    }

    @Test
    fun topBarTitleStyles_matchTheSpec() {
        val styles = SpecFiles.component("TopBar").obj("tokens").obj("titleStyles")
        assertSoftly {
            TopBarType.entries.forEach { type -> withClue("TopBar $type") { type.titleStyle(AppTypography) shouldBe AppTypography.role(styles.string(type.name)) } }
        }
    }
}

/** Token tables of the custom display components: Avatar sizes and presence colors, StatusTag and QuantityStepper sizes, file type tints, shared tones. */
class CustomComponentTokensParityTest {
    @Test
    fun avatarSizesAndPresenceColors_matchTheSpec() {
        val tokens = SpecFiles.component("Avatar").obj("tokens")
        assertSoftly {
            ComponentSize.entries.forEach { size -> withClue("Avatar $size") { size.avatarSize.value shouldBe tokens.obj("sizes").float(size.name) } }
            listOf(LightColors to LightExtendedColors, DarkColors to DarkExtendedColors).forEach { (scheme, extended) ->
                PresenceStatus.entries.forEach { status ->
                    val expected = tokens.obj("status")[status.name].stringOrNull()?.let { scheme.role(it, extended) }
                    withClue("presence $status") { status.color(scheme, extended) shouldBe expected }
                }
            }
        }
    }

    @Test
    fun statusTagAndStepperSizes_matchTheSpec() {
        val tags = SpecFiles.component("StatusTag").obj("tokens").obj("sizes")
        val steppers = SpecFiles.component("QuantityStepper").obj("tokens").obj("sizes")
        assertSoftly {
            TagSize.entries.forEach { size ->
                val spec = tags.obj(size.name)
                withClue("StatusTag $size") {
                    listOf(size.tokens.height, size.tokens.padding, size.tokens.iconSize).map(Dp::value) shouldBe listOf("height", "padding", "icon").map(spec::float)
                    size.tokens.textStyle(AppTypography) shouldBe AppTypography.role(spec.string("textStyle"))
                }
            }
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

    @Test
    fun everyToneTable_isTheSharedStatusTone() {
        val shared = SpecFiles.component("InlineBanner").obj("tokens").obj("tones")
        assertSoftly {
            listOf("StatusTag", "CouponTicket").forEach { name -> withClue("$name tones") { SpecFiles.component(name).obj("tokens").obj("tones") shouldBe shared } }
        }
    }
}

/** The spec's toggle color rule (components.js `toggleColors`): checked/unchecked roles fall back to the plain ones; no container = transparent. */
private fun ColorScheme.expected(style: JsonObject, checked: Boolean?): StyleColors {
    fun pick(prefix: String, base: String) = (if (prefix.isEmpty()) null else style[prefix + base.replaceFirstChar(Char::uppercase)].stringOrNull()) ?: style[base].stringOrNull()
    val prefix = when (checked) {
        true -> "checked"
        false -> "unchecked"
        null -> ""
    }
    return StyleColors(pick(prefix, "container")?.let(::role) ?: Color.Transparent, role(pick(prefix, "content")!!))
}

/**
 * Color getters on ColorScheme are mangled (`getPrimary-0d7_KjU`) because Color is an inline class. Roles M3 doesn't
 * have (success, warning, info) come from [extended].
 */
private fun ColorScheme.role(name: String, extended: ExtendedColors? = null): Color {
    val getter = "get" + name.replaceFirstChar(Char::uppercase)
    fun Any.colorOrNull() = javaClass.methods.firstOrNull { it.name == getter || it.name.startsWith("$getter-") }?.let { Color((it.invoke(this) as Long).toULong()) }
    return colorOrNull() ?: extended?.colorOrNull() ?: error("No color role $name")
}

private fun Typography.role(name: String): TextStyle = Typography::class.java.getMethod("get" + name.replaceFirstChar(Char::uppercase)).invoke(this) as TextStyle

private fun Spacing.dp(name: String): Float = Spacing.javaClass.methods.first { it.name == "get$name" || it.name.startsWith("get$name-") }.invoke(this) as Float

private fun String.pascal(): String = replaceFirstChar(Char::uppercase)