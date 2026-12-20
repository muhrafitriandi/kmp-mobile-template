package com.yandey.kmplate.core.designsystem.layout

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.yandey.kmplate.core.designsystem.component.ShimmerEffect
import com.yandey.kmplate.core.designsystem.component.ShimmerState
import com.yandey.kmplate.core.designsystem.component.rememberShimmer
import com.yandey.kmplate.core.designsystem.generated.resources.Res
import com.yandey.kmplate.core.designsystem.generated.resources.cd_loading
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import org.jetbrains.compose.resources.stringResource

/**
 * A loading skeleton made of the real layout: [content] stacks the screen's own rows in their placeholder mode (e.g.
 * `ListRow(shimmer = shimmer)`, `Modifier.shimmer(shimmer)`), so the skeleton lines up with what loads. One [effect]
 * (the theme's by default) moves every placeholder as one. Screen readers hear "Loading" once; rows past its bounds are
 * cut off.
 */
@Composable
fun Skeleton(
    modifier: Modifier = Modifier,
    effect: ShimmerEffect = AppTheme.shimmerEffect,
    content: @Composable ColumnScope.(shimmer: ShimmerState) -> Unit,
) {
    val shimmer = rememberShimmer(effect)
    val loading = stringResource(Res.string.cd_loading)
    Column(modifier.clipToBounds().clearAndSetSemantics { contentDescription = loading }) { content(shimmer) }
}