package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.takeOrElse
import com.yandey.kmplate.core.designsystem.generated.resources.Res
import com.yandey.kmplate.core.designsystem.generated.resources.common_password_empty
import com.yandey.kmplate.core.designsystem.generated.resources.common_password_fair
import com.yandey.kmplate.core.designsystem.generated.resources.common_password_rule_case
import com.yandey.kmplate.core.designsystem.generated.resources.common_password_rule_length
import com.yandey.kmplate.core.designsystem.generated.resources.common_password_rule_number
import com.yandey.kmplate.core.designsystem.generated.resources.common_password_rule_symbol
import com.yandey.kmplate.core.designsystem.generated.resources.common_password_strong
import com.yandey.kmplate.core.designsystem.generated.resources.common_password_weak
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.ShapeTokens
import com.yandey.kmplate.core.designsystem.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/**
 * Color overrides for [PasswordStrengthMeter]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property weakColor The weak color.
 * @property mediumColor The medium color.
 * @property strongColor The strong color.
 * @property trackColor The track color.
 */
@Immutable
data class PasswordStrengthMeterColors(
    val weakColor: Color = Color.Unspecified,
    val mediumColor: Color = Color.Unspecified,
    val strongColor: Color = Color.Unspecified,
    val trackColor: Color = Color.Unspecified,
)

/** Default values for [PasswordStrengthMeter]. */
object PasswordStrengthMeterDefaults {
    /** [PasswordStrengthMeterColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    fun colors(
        weakColor: Color = Color.Unspecified,
        mediumColor: Color = Color.Unspecified,
        strongColor: Color = Color.Unspecified,
        trackColor: Color = Color.Unspecified,
    ): PasswordStrengthMeterColors = PasswordStrengthMeterColors(weakColor, mediumColor, strongColor, trackColor)
}

/**
 * Shows how strong [password] is while it's typed: [segments] bars fill with the score, an optional Weak / Fair /
 * Strong label, and an optional checklist of the rules (length ≥ [minLength], mixed case, a number, a symbol).
 * A visual hint only: real password rules belong in the domain's validator.
 */
@Composable
fun PasswordStrengthMeter(
    password: String,
    modifier: Modifier = Modifier,
    segments: Int = 4,
    minLength: Int = 8,
    showLabel: Boolean = true,
    showChecklist: Boolean = false,
    colors: PasswordStrengthMeterColors = PasswordStrengthMeterDefaults.colors(),
    segmentHeight: Dp = Dp.Unspecified,
    segmentGap: Dp = Dp.Unspecified,
) {
    val strength = PasswordStrength.of(password, minLength)
    val extended = AppTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    val strongColor = colors.strongColor.takeOrElse { extended.success }
    val levelColor = when (strength.level) {
        PasswordStrength.Level.Weak -> colors.weakColor.takeOrElse { scheme.error }
        PasswordStrength.Level.Fair -> colors.mediumColor.takeOrElse { extended.warning }
        PasswordStrength.Level.Strong -> strongColor
    }
    val filled = if (password.isEmpty()) 0 else strength.filledSegments(segments)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(segmentGap.takeOrElse { DefaultSegmentGap })) {
            repeat(segments) { index ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(segmentHeight.takeOrElse { DefaultSegmentHeight })
                        .background(if (index < filled) levelColor else colors.trackColor.takeOrElse { scheme.surfaceContainerHighest }, ShapeTokens.Full),
                )
            }
        }
        if (showLabel) {
            val label = when {
                password.isEmpty() -> Res.string.common_password_empty
                strength.level == PasswordStrength.Level.Weak -> Res.string.common_password_weak
                strength.level == PasswordStrength.Level.Fair -> Res.string.common_password_fair
                else -> Res.string.common_password_strong
            }
            Text(stringResource(label), color = if (password.isEmpty()) scheme.onSurfaceVariant else levelColor, style = MaterialTheme.typography.labelMedium)
        }
        if (showChecklist) RuleChecklist(strength, minLength, strongColor)
    }
}

/** How many of [segments] a typed password fills: always one, because a weak password isn't an empty one. */
internal fun PasswordStrength.filledSegments(segments: Int): Int = (ratio * segments).roundToInt().coerceAtLeast(1)

/** One row per rule: a check when met, an empty circle when not. */
@Composable
private fun RuleChecklist(
    strength: PasswordStrength,
    minLength: Int,
    metColor: Color,
) {
    val scheme = MaterialTheme.colorScheme
    val rules = listOf(
        stringResource(Res.string.common_password_rule_length, minLength) to strength.longEnough,
        stringResource(Res.string.common_password_rule_case) to strength.mixedCase,
        stringResource(Res.string.common_password_rule_number) to strength.hasNumber,
        stringResource(Res.string.common_password_rule_symbol) to strength.hasSymbol,
    )
    Column(Modifier.padding(top = Spacing.Xs), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
        rules.forEach { (text, met) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(RuleIconSpacing)) {
                Icon(
                    painter = if (met) AppIcons.CheckCircle else AppIcons.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (met) metColor else scheme.outline,
                    modifier = Modifier.size(RuleIconSize),
                )
                Text(text, color = if (met) scheme.onSurface else scheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/**
 * The spec's score (components.js `passwordScore`): four rules plus a bonus for [minLength] + 4 characters, out of 5.
 * Letters and digits are ASCII on purpose, like the spec: any other character (é, emoji) counts as a symbol.
 */
internal data class PasswordStrength(
    val longEnough: Boolean,
    val mixedCase: Boolean,
    val hasNumber: Boolean,
    val hasSymbol: Boolean,
    val ratio: Float,
) {
    enum class Level { Weak, Fair, Strong }

    val level: Level
        get() = when {
            ratio < FAIR_FROM -> Level.Weak
            ratio < STRONG_FROM -> Level.Fair
            else -> Level.Strong
        }

    companion object {
        private const val POINTS = 5f
        private const val BONUS_EXTRA_LENGTH = 4
        private const val FAIR_FROM = 0.4f
        private const val STRONG_FROM = 0.8f

        fun of(password: String, minLength: Int): PasswordStrength {
            val longEnough = password.length >= minLength
            val mixedCase = password.any { it in 'a'..'z' } && password.any { it in 'A'..'Z' }
            val hasNumber = password.any { it in '0'..'9' }
            val hasSymbol = password.any { it !in 'a'..'z' && it !in 'A'..'Z' && it !in '0'..'9' }
            val met = listOf(longEnough, mixedCase, hasNumber, hasSymbol).count { it } + if (password.length >= minLength + BONUS_EXTRA_LENGTH) 1 else 0
            return PasswordStrength(longEnough, mixedCase, hasNumber, hasSymbol, if (password.isEmpty()) 0f else met / POINTS)
        }
    }
}

private val DefaultSegmentHeight = 4.dp
private val DefaultSegmentGap = 4.dp
private val RuleIconSize = 16.dp
private val RuleIconSpacing = 6.dp

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun PasswordStrengthMeterStatesPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
        PasswordStrengthMeter(password = "")
        PasswordStrengthMeter(password = "abc")
        PasswordStrengthMeter(password = "glacier26")
        PasswordStrengthMeter(password = "Glacier-2026!", showChecklist = true)
        PasswordStrengthMeter(password = "Glacier26", segments = 5, segmentHeight = 8.dp, segmentGap = 8.dp)
    }
}