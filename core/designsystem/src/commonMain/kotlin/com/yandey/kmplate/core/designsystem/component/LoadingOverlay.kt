package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.yandey.kmplate.core.designsystem.generated.resources.Res
import com.yandey.kmplate.core.designsystem.generated.resources.cd_loading
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.ShapeTokens
import com.yandey.kmplate.core.designsystem.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** Blocking dims the screen and stops input; Inline shows only the indicator, for one region. */
enum class LoadingMode { Blocking, Inline }

/**
 * Color overrides for [LoadingOverlay]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property scrimColor The scrim color.
 * @property indicatorColor The indicator color.
 */
@Immutable
data class LoadingOverlayColors(
    val scrimColor: Color = Color.Unspecified,
    val indicatorColor: Color = Color.Unspecified,
)

/** Default values for [LoadingOverlay]. */
object LoadingOverlayDefaults {
    /** [LoadingOverlayColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    fun colors(scrimColor: Color = Color.Unspecified, indicatorColor: Color = Color.Unspecified): LoadingOverlayColors = LoadingOverlayColors(scrimColor, indicatorColor)
}

private const val DEFAULT_SCRIM_OPACITY = 0.32f
private val BlockingIndicatorSize = 56.dp
private val InlineIndicatorSize = 40.dp

/**
 * Shows that a command is running. Draw it inside the layout, on top of the content it covers (last child of a Box),
 * never as a dialog window. [LoadingMode.Blocking] dims that area with a scrim at [scrimOpacity] (0..1), swallows
 * taps so a form can't be submitted twice, and shows [message] under a contained [MorphLoader].
 * [LoadingMode.Inline] draws only the indicator. Screen readers hear [message] or "Loading". [visible] = false draws
 * nothing.
 */
@Composable
fun LoadingOverlay(
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    mode: LoadingMode = LoadingMode.Blocking,
    message: String? = null,
    colors: LoadingOverlayColors = LoadingOverlayDefaults.colors(),
    scrimOpacity: Float = DEFAULT_SCRIM_OPACITY,
) {
    if (!visible) return
    val scheme = MaterialTheme.colorScheme
    val announcement = message ?: stringResource(Res.string.cd_loading)
    val indicatorColors = MorphLoaderDefaults.colors(indicatorColor = colors.indicatorColor)
    when (mode) {
        LoadingMode.Blocking -> Box(
            modifier = modifier
                .fillMaxSize()
                .background(colors.scrimColor.takeOrElse { scheme.scrim }.copy(alpha = scrimOpacity.coerceIn(0f, 1f)))
                // clearAndSetSemantics first, so the tap-swallowing clickable below isn't announced as a button.
                .clearAndSetSemantics { contentDescription = announcement }
                .clickable(interactionSource = null, indication = null, onClick = {}),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
                MorphLoader(Modifier.size(BlockingIndicatorSize), contained = true, colors = indicatorColors)
                // On a container of its own: the scrim lets the screen through, so no text color is readable on all of them.
                message?.let {
                    Surface(shape = ShapeTokens.Large, color = scheme.inverseSurface, contentColor = scheme.inverseOnSurface) {
                        Text(it, Modifier.padding(horizontal = Spacing.L, vertical = Spacing.S), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                    }
                }
            }
        }

        LoadingMode.Inline -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            MorphLoader(Modifier.size(InlineIndicatorSize).clearAndSetSemantics { contentDescription = announcement }, colors = indicatorColors)
        }
    }
}

@Composable
private fun SampleContent() = Column {
    ListRow(headline = "Glacier hike", supportingText = "Saturday · 6.4 km", trailingContent = { Text("7:05") })
    ListRow(headline = "Lake swim", supportingText = "Sunday · 1.2 km", trailingContent = { Text("9:30") })
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun LoadingOverlayBlockingPreview() {
    Box {
        SampleContent()
        LoadingOverlay(message = "Saving trip…")
    }
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun LoadingOverlayInlinePreview() {
    Box {
        SampleContent()
        LoadingOverlay(mode = LoadingMode.Inline)
    }
}