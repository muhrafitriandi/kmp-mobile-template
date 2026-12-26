package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CardElevation
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.Spacing

/** Elevated = shadow on the surface, Filled = a tinted container, Outlined = a border and no shadow. */
enum class CardStyle { Elevated, Filled, Outlined }

/**
 * Color overrides for [ContentCard]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property containerColor The container color.
 * @property contentColor The content color.
 */
@Immutable
data class ContentCardColors(
    val containerColor: Color = Color.Unspecified,
    val contentColor: Color = Color.Unspecified,
)

/** Default values for [ContentCard]. */
object ContentCardDefaults {
    /** [ContentCardColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    fun colors(containerColor: Color = Color.Unspecified, contentColor: Color = Color.Unspecified): ContentCardColors = ContentCardColors(containerColor, contentColor)
}

private val CardContentPadding = PaddingValues(Spacing.L)
private val MediaHeight = 160.dp

/**
 * A container for one subject (M3 ElevatedCard / Card / OutlinedCard): [media] on top, then [title], [body] and
 * [actions] (laid out in a row at the end). With [onClick] the whole card is one touch target; [enabled] greys it out.
 */
@Composable
fun ContentCard(
    modifier: Modifier = Modifier,
    style: CardStyle = CardStyle.Elevated,
    media: (@Composable () -> Unit)? = null,
    title: String? = null,
    body: String? = null,
    actions: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    colors: ContentCardColors = ContentCardDefaults.colors(),
    contentPadding: PaddingValues? = null,
    shape: Shape? = null,
    elevation: Dp = Dp.Unspecified,
    border: BorderStroke? = null,
) {
    val content: @Composable ColumnScope.() -> Unit = {
        media?.invoke()
        Column(Modifier.padding(contentPadding ?: CardContentPadding), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            title?.let { Text(it, style = MaterialTheme.typography.titleLarge) }
            body?.let { Text(it, color = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else Color.Unspecified, style = MaterialTheme.typography.bodyMedium) }
            actions?.let { Row(Modifier.fillMaxWidth().padding(top = Spacing.Xs), horizontalArrangement = Arrangement.spacedBy(Spacing.S, Alignment.End)) { it() } }
        }
    }
    val cardShape = shape ?: CardDefaults.shape
    when (style) {
        CardStyle.Elevated -> {
            val cardColors = CardDefaults.elevatedCardColors().override(colors)
            val cardElevation = elevation.cardElevation { CardDefaults.elevatedCardElevation() }
            if (onClick != null) {
                ElevatedCard(onClick, modifier, enabled, cardShape, cardColors, cardElevation, content = content)
            } else {
                ElevatedCard(modifier, cardShape, cardColors, cardElevation, content)
            }
        }

        CardStyle.Filled -> {
            val cardColors = CardDefaults.cardColors().override(colors)
            val cardElevation = elevation.cardElevation { CardDefaults.cardElevation() }
            if (onClick != null) {
                Card(onClick, modifier, enabled, cardShape, cardColors, cardElevation, border, content = content)
            } else {
                Card(modifier, cardShape, cardColors, cardElevation, border, content)
            }
        }

        CardStyle.Outlined -> {
            val cardColors = CardDefaults.outlinedCardColors().override(colors)
            val cardElevation = elevation.cardElevation { CardDefaults.outlinedCardElevation() }
            val cardBorder = border ?: CardDefaults.outlinedCardBorder(enabled)
            if (onClick != null) {
                OutlinedCard(onClick, modifier, enabled, cardShape, cardColors, cardElevation, cardBorder, content = content)
            } else {
                OutlinedCard(modifier, cardShape, cardColors, cardElevation, cardBorder, content)
            }
        }
    }
}

private fun CardColors.override(colors: ContentCardColors) = copy(containerColor = colors.containerColor, contentColor = colors.contentColor)

@Composable
private fun Dp.cardElevation(default: @Composable () -> CardElevation): CardElevation =
    if (isSpecified) CardDefaults.cardElevation(this, this, this, this, this, this) else default()

@Composable
internal fun SampleMedia() = Surface(Modifier.fillMaxWidth().height(MediaHeight), color = MaterialTheme.colorScheme.tertiaryContainer) {}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun ContentCardStylesPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
        CardStyle.entries.forEach { ContentCard(style = it, title = "Glacier hike", body = "6.4 km loop · 3 h. Early-bird price until Friday.") }
    }
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun ContentCardFullPreview() {
    ContentCard(
        modifier = Modifier.padding(Spacing.L),
        media = { SampleMedia() },
        title = "Glacier hike",
        body = "6.4 km loop · 3 h. Early-bird price until Friday.",
        actions = {
            BoxButton(text = "Details", onClick = {}, style = ButtonStyle.Text)
            BoxButton(text = "Book", onClick = {})
        },
        onClick = {},
    )
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun ContentCardDisabledPreview() {
    ContentCard(modifier = Modifier.padding(Spacing.L), title = "Sold out", body = "Next date opens in May.", onClick = {}, enabled = false)
}