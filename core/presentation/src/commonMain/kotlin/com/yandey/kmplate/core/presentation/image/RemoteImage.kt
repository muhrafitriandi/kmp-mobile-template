package com.yandey.kmplate.core.presentation.image

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import com.yandey.kmplate.core.designsystem.theme.Spacing

/** The fallback takes this part of the picture's width and height, so it is small in a list and large on a page. */
internal const val FALLBACK_FRACTION: Float = 0.4f

/**
 * A picture from a URL, or from the path of a `LocalFile`, and the only way a feature shows one (ADR 0037). The space it takes in [modifier] is a plain
 * surface while the picture loads, and shows [fallback] when there is none ([url] is null or blank) or it can't be
 * loaded. The fallback grows and shrinks with the picture.
 *
 * A failed picture is tried again the next time it comes onto the screen, here or on another screen. The fallback stays
 * until the picture is there, so it doesn't come and go while the user scrolls.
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
    val hasUrl = !url.isNullOrBlank()
    var showFallback by remember(url) { mutableStateOf(!hasUrl || url in FailedImages) }
    Box(
        modifier = modifier.clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        if (showFallback) {
            Icon(fallback, contentDescription, Modifier.fillMaxSize(FALLBACK_FRACTION), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (hasUrl) {
            AsyncImage(
                model = url,
                // Said once: by the fallback, or by the picture.
                contentDescription = contentDescription.takeUnless { showFallback },
                modifier = Modifier.matchParentSize(),
                contentScale = contentScale,
                onSuccess = {
                    FailedImages -= url
                    showFallback = false
                },
                onError = {
                    FailedImages += url
                    showFallback = true
                },
            )
        }
    }
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun RemoteImageMissingPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        RemoteImage(url = null, contentDescription = "The moon", modifier = Modifier.size(32.dp))
        RemoteImage(url = null, contentDescription = "The moon", modifier = Modifier.size(56.dp), shape = CircleShape, fallback = AppIcons.Person)
        RemoteImage(url = null, contentDescription = "The moon", modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f), shape = ShapeTokens.Large)
    }
}