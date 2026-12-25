package com.yandey.kmplate.core.presentation.image

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.ShapeTokens

private val FallbackIconSize = 24.dp

/**
 * A picture from a URL, or from the path of a `LocalFile`, and the only way a feature shows one (ADR 0037). The space it takes in [modifier] is a plain
 * surface while the picture loads, and shows [fallback] when there is none ([url] is null or blank) or it can't be
 * loaded. A failed picture is tried again the next time it comes onto the screen.
 *
 * Give it a size, so nothing moves when the picture arrives. [contentDescription] is null for a picture that only
 * decorates what the text next to it already says.
 */
@Composable
fun RemoteImage(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    shape: Shape = ShapeTokens.Small,
    contentScale: ContentScale = ContentScale.Crop,
    fallback: Painter = AppIcons.Image,
) {
    var missing by remember(url) { mutableStateOf(url.isNullOrBlank()) }
    Box(
        modifier = modifier.clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        if (missing) {
            Icon(fallback, contentDescription, Modifier.size(FallbackIconSize), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            AsyncImage(
                model = url,
                contentDescription = contentDescription,
                modifier = Modifier.matchParentSize(),
                contentScale = contentScale,
                onError = { missing = true },
            )
        }
    }
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun RemoteImageMissingPreview() = RemoteImage(url = null, contentDescription = "The moon", modifier = Modifier.size(120.dp))