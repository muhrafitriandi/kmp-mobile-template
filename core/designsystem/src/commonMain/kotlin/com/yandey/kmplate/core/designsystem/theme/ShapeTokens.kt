package com.yandey.kmplate.core.designsystem.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** Corner radii from docs/design-system/styles/tokens.css (`--md-shape-*`), the M3 Expressive shape scale. */
object ShapeTokens {
    /** `--md-shape-none`: 0 dp corners. */
    val None: RoundedCornerShape = RoundedCornerShape(0.dp)

    /** `--md-shape-extraSmall`: 4 dp corners. */
    val ExtraSmall: RoundedCornerShape = RoundedCornerShape(4.dp)

    /** `--md-shape-small`: 8 dp corners. */
    val Small: RoundedCornerShape = RoundedCornerShape(8.dp)

    /** `--md-shape-medium`: 12 dp corners. */
    val Medium: RoundedCornerShape = RoundedCornerShape(12.dp)

    /** `--md-shape-large`: 16 dp corners. */
    val Large: RoundedCornerShape = RoundedCornerShape(16.dp)

    /** `--md-shape-largeIncreased`: 20 dp corners. */
    val LargeIncreased: RoundedCornerShape = RoundedCornerShape(20.dp)

    /** `--md-shape-extraLarge`: 28 dp corners. */
    val ExtraLarge: RoundedCornerShape = RoundedCornerShape(28.dp)

    /** `--md-shape-extraLargeIncreased`: 32 dp corners. */
    val ExtraLargeIncreased: RoundedCornerShape = RoundedCornerShape(32.dp)

    /** `--md-shape-extraExtraLarge`: 48 dp corners. */
    val ExtraExtraLarge: RoundedCornerShape = RoundedCornerShape(48.dp)

    /** `--md-shape-full`: fully rounded (a circle or a pill). */
    val Full: RoundedCornerShape = CircleShape
}

/** The M3 shape scale built from [ShapeTokens], for `MaterialTheme.shapes`. */
val AppShapes: Shapes = Shapes(
    extraSmall = ShapeTokens.ExtraSmall,
    small = ShapeTokens.Small,
    medium = ShapeTokens.Medium,
    large = ShapeTokens.Large,
    largeIncreased = ShapeTokens.LargeIncreased,
    extraLarge = ShapeTokens.ExtraLarge,
    extraLargeIncreased = ShapeTokens.ExtraLargeIncreased,
    extraExtraLarge = ShapeTokens.ExtraExtraLarge,
)