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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import com.yandey.kmplate.core.designsystem.component.rememberShimmer
import com.yandey.kmplate.core.designsystem.component.shimmer
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.ShapeTokens
import com.yandey.kmplate.core.designsystem.theme.Spacing
import kotlinx.coroutines.delay
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

/** The fallback takes this part of the picture's width and height, so it is small in a list and large on a page. */
internal const val FALLBACK_FRACTION: Float = 0.4f

/** A picture that arrives sooner never shows the shimmer, which would only flash. */
private val ShimmerDelay = 200.milliseconds

/** What the space of a picture shows. */
private enum class Look { Loading, Fallback, Picture }

/**
 * A picture from a URL, or from the path of a `LocalFile`, and the only way a feature shows one (ADR 0037). The space
 * it takes in [modifier] shimmers while the picture loads, and shows [fallback] when there is none ([url] is null or
 * blank) or it can't be loaded. The fallback grows and shrinks with the picture. A picture that another screen showed
 * smaller appears at once and turns sharp when the larger one is ready.
 *
 * A failed picture is tried again the next time it comes onto the screen, here or on another screen; one that took long
 * to fail, a minute later. The fallback stays until the picture is there, so it doesn't come and go while the user
 * scrolls.
 *
 * Give it a size, so nothing moves when the picture arrives. [contentDescription] is null for a picture that only
 * decorates what the text next to it already says. In a list, `PreloadImages` loads the next ones early.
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
    val source = url?.takeUnless { it.isBlank() }
    var look by remember(source) { mutableStateOf(if (source == null || source in failedImages) Look.Fallback else Look.Loading) }
    Box(
        modifier = modifier.clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        when (look) {
            Look.Loading -> LoadingShimmer(Modifier.matchParentSize())
            Look.Fallback -> Icon(fallback, contentDescription, Modifier.fillMaxSize(FALLBACK_FRACTION), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Look.Picture -> Unit
        }
        if (source != null && mayLoad(source)) {
            Download(
                url = source,
                // Said once: by the fallback, or by the picture.
                contentDescription = contentDescription.takeUnless { look == Look.Fallback },
                contentScale = contentScale,
                onLook = { look = it },
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

/** False while a picture that failed waits for its next try. */
@Composable
private fun mayLoad(url: String): Boolean {
    var waiting by remember(url) { mutableStateOf(failedImages.pauseLeft(url) > Duration.ZERO) }
    if (waiting) {
        LaunchedEffect(url) {
            delay(failedImages.pauseLeft(url))
            waiting = false
        }
    }
    return !waiting
}

/** Loads and draws the picture, and says what the space around it should show. */
@Composable
private fun Download(
    url: String,
    contentDescription: String?,
    contentScale: ContentScale,
    onLook: (Look) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalPlatformContext.current
    // The same picture in another size, if it is still in memory: the list's thumbnail on the page behind it.
    val request = remember(url, context) { ImageRequest.Builder(context).data(url).placeholderMemoryCacheKey(url).build() }
    val started = remember(url) { TimeSource.Monotonic.markNow() }
    AsyncImage(
        model = request,
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = contentScale,
        onLoading = { if (it.painter != null) onLook(Look.Picture) },
        onSuccess = {
            failedImages.remove(url)
            onLook(Look.Picture)
        },
        onError = {
            failedImages.add(url, took = started.elapsedNow())
            onLook(Look.Fallback)
        },
    )
}

@Composable
private fun LoadingShimmer(modifier: Modifier = Modifier) {
    // Saved, so a row that scrolls away and back shimmers on at once.
    var visible by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(ShimmerDelay)
        visible = true
    }
    // The picture's own shape clips it.
    if (visible) Box(modifier.shimmer(rememberShimmer(), RectangleShape))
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