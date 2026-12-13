package com.yandey.kmplate.core.designsystem.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** Corner radii from docs/design-system/styles/tokens.css (`--md-shape-*`), the M3 Expressive shape scale. */
public object ShapeTokens {
    public val None: RoundedCornerShape = RoundedCornerShape(0.dp)
    public val ExtraSmall: RoundedCornerShape = RoundedCornerShape(4.dp)
    public val Small: RoundedCornerShape = RoundedCornerShape(8.dp)
    public val Medium: RoundedCornerShape = RoundedCornerShape(12.dp)
    public val Large: RoundedCornerShape = RoundedCornerShape(16.dp)
    public val LargeIncreased: RoundedCornerShape = RoundedCornerShape(20.dp)
    public val ExtraLarge: RoundedCornerShape = RoundedCornerShape(28.dp)
    public val ExtraLargeIncreased: RoundedCornerShape = RoundedCornerShape(32.dp)
    public val ExtraExtraLarge: RoundedCornerShape = RoundedCornerShape(48.dp)
    public val Full: RoundedCornerShape = CircleShape
}

public val AppShapes: Shapes = Shapes(
    extraSmall = ShapeTokens.ExtraSmall,
    small = ShapeTokens.Small,
    medium = ShapeTokens.Medium,
    large = ShapeTokens.Large,
    largeIncreased = ShapeTokens.LargeIncreased,
    extraLarge = ShapeTokens.ExtraLarge,
    extraLargeIncreased = ShapeTokens.ExtraLargeIncreased,
    extraExtraLarge = ShapeTokens.ExtraExtraLarge,
)