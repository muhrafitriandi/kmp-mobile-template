package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yandey.kmplate.core.designsystem.generated.resources.Res
import com.yandey.kmplate.core.designsystem.generated.resources.cd_loading
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.ShapeTokens
import com.yandey.kmplate.core.designsystem.theme.Spacing
import org.jetbrains.compose.resources.stringResource

// The playground's skeleton geometry (components.js `shimmerTemplate`).
private val RowAvatar = 40.dp
private val ProfileAvatar = 72.dp
private val RowTitleLine = 14.dp
private val TitleLine = 18.dp
private val HeadlineLine = 24.dp
private val MediaHeight = 140.dp
private val ButtonWidth = 88.dp
private val ButtonHeight = 40.dp
private val StatHeight = 48.dp
private val ButtonShape = RoundedCornerShape(20.dp)
private const val PROFILE_STATS = 3

/**
 * A whole skeleton in one call: the layout of a list, card, profile or article, all shimmering together under one
 * animation clock. [rows] repeats the list rows or article paragraphs. Screen readers hear one "Loading".
 */
@Composable
public fun ShimmerTemplate(
    modifier: Modifier = Modifier,
    layout: ShimmerLayout = ShimmerLayout.ListRow,
    rows: Int = 3,
    direction: ShimmerDirection = ShimmerDirection.LeftToRight,
    angle: Float = 20f,
    durationMillis: Int = 1400,
    delayMillis: Int = 0,
    highlightWidth: Int = 40,
    animated: Boolean = true,
    colors: ShimmerColors = ShimmerDefaults.colors(),
) {
    val look = shimmerLook(direction, angle, durationMillis, delayMillis, highlightWidth, animated, colors)
    val progress = shimmerProgress(look)
    val loading = stringResource(Res.string.cd_loading)
    val block: @Composable (Modifier, Shape) -> Unit = { blockModifier, shape -> ShimmerBlock(blockModifier, look, progress, shape) }
    val line: @Composable (Float, Dp) -> Unit = { width, height -> block(Modifier.fillMaxWidth(width).height(height), ShimmerLineShape) }
    val count = rows.coerceAtLeast(1)
    Column(modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = loading }, verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        when (layout) {
            ShimmerLayout.ListRow -> repeat(count) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.M)) {
                    block(Modifier.size(RowAvatar), CircleShape)
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        line(0.7f, RowTitleLine)
                        line(0.45f, ShimmerLineHeight)
                    }
                }
            }

            ShimmerLayout.Card -> {
                block(Modifier.fillMaxWidth().height(MediaHeight), ShapeTokens.Medium)
                line(0.6f, TitleLine)
                line(0.9f, ShimmerLineHeight)
                line(0.75f, ShimmerLineHeight)
                block(Modifier.width(ButtonWidth).height(ButtonHeight), ButtonShape)
            }

            ShimmerLayout.Profile -> ProfileSkeleton(block, line)

            ShimmerLayout.Article -> {
                line(0.85f, HeadlineLine)
                line(0.4f, ShimmerLineHeight)
                repeat(count) {
                    Column(Modifier.padding(top = Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                        line(1f, ShimmerLineHeight)
                        line(1f, ShimmerLineHeight)
                        line(0.65f, ShimmerLineHeight)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileSkeleton(block: @Composable (Modifier, Shape) -> Unit, line: @Composable (Float, Dp) -> Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        block(Modifier.size(ProfileAvatar), CircleShape)
        line(0.5f, TitleLine)
        line(0.35f, ShimmerLineHeight)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
            repeat(PROFILE_STATS) { block(Modifier.weight(1f).height(StatHeight), ShapeTokens.Medium) }
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun ShimmerTemplateLayoutsPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.Xl)) {
        ShimmerLayout.entries.forEach { ShimmerTemplate(layout = it, rows = 2, animated = false) }
    }
}