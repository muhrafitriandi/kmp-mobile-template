package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LoadingIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.Spacing

/**
 * Color overrides for [MorphLoader]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property indicatorColor The indicator color.
 * @property containerColor The container color.
 */
@Immutable
public data class MorphLoaderColors(
    val indicatorColor: Color = Color.Unspecified,
    val containerColor: Color = Color.Unspecified,
)

/** Default values for [MorphLoader]. */
public object MorphLoaderDefaults {
    /** [MorphLoaderColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    public fun colors(indicatorColor: Color = Color.Unspecified, containerColor: Color = Color.Unspecified): MorphLoaderColors = MorphLoaderColors(indicatorColor, containerColor)
}

/**
 * The Expressive loading indicator, a shape that morphs while content loads (M3 LoadingIndicator /
 * ContainedLoadingIndicator), for waits under a few seconds. [contained] puts it on a container. Size it with
 * `Modifier.size(...)` (48 dp by default).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
public fun MorphLoader(
    modifier: Modifier = Modifier,
    contained: Boolean = false,
    colors: MorphLoaderColors = MorphLoaderDefaults.colors(),
) {
    if (contained) {
        ContainedLoadingIndicator(
            modifier = modifier,
            containerColor = colors.containerColor.takeOrElse { LoadingIndicatorDefaults.containedContainerColor },
            indicatorColor = colors.indicatorColor.takeOrElse { LoadingIndicatorDefaults.containedIndicatorColor },
        )
    } else {
        LoadingIndicator(modifier = modifier, color = colors.indicatorColor.takeOrElse { LoadingIndicatorDefaults.indicatorColor })
    }
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun MorphLoaderStatesPreview() {
    Row(Modifier.padding(Spacing.L), horizontalArrangement = Arrangement.spacedBy(Spacing.L)) {
        MorphLoader()
        MorphLoader(contained = true)
        MorphLoader(Modifier.size(96.dp), contained = true)
    }
}