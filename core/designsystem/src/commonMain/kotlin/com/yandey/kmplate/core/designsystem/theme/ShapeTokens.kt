package com.yandey.kmplate.core.designsystem.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** Corner radii from docs/design-system/styles/tokens.css (`--md-shape-*`), the M3 Expressive shape scale. */
object ShapeTokens {
    val None = RoundedCornerShape(0.dp)
    val ExtraSmall = RoundedCornerShape(4.dp)
    val Small = RoundedCornerShape(8.dp)
    val Medium = RoundedCornerShape(12.dp)
    val Large = RoundedCornerShape(16.dp)
    val LargeIncreased = RoundedCornerShape(20.dp)
    val ExtraLarge = RoundedCornerShape(28.dp)
    val ExtraLargeIncreased = RoundedCornerShape(32.dp)
    val ExtraExtraLarge = RoundedCornerShape(48.dp)
    val Full = CircleShape
}

val AppShapes = Shapes(
    extraSmall = ShapeTokens.ExtraSmall,
    small = ShapeTokens.Small,
    medium = ShapeTokens.Medium,
    large = ShapeTokens.Large,
    largeIncreased = ShapeTokens.LargeIncreased,
    extraLarge = ShapeTokens.ExtraLarge,
    extraLargeIncreased = ShapeTokens.ExtraLargeIncreased,
    extraExtraLarge = ShapeTokens.ExtraExtraLarge,
)