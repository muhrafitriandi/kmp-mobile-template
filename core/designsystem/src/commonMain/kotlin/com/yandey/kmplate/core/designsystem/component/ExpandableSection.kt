package com.yandey.kmplate.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.yandey.kmplate.core.designsystem.generated.resources.Res
import com.yandey.kmplate.core.designsystem.generated.resources.common_collapsed
import com.yandey.kmplate.core.designsystem.generated.resources.common_expanded
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.Elevation
import com.yandey.kmplate.core.designsystem.theme.ShapeTokens
import com.yandey.kmplate.core.designsystem.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** Which end of the header the expand chevron sits at. */
enum class ChevronPosition { Start, End }

/** Plain = flat on the surface, Card = a raised container, Outlined = a bordered container. */
enum class SectionStyle { Plain, Card, Outlined }

/**
 * Color overrides for [ExpandableSection]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property containerColor The container color.
 * @property headerColor The header color.
 */
@Immutable
data class ExpandableSectionColors(
    val containerColor: Color = Color.Unspecified,
    val headerColor: Color = Color.Unspecified,
)

/** Default values for [ExpandableSection]. */
object ExpandableSectionDefaults {
    /** [ExpandableSectionColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    fun colors(containerColor: Color = Color.Unspecified, headerColor: Color = Color.Unspecified): ExpandableSectionColors = ExpandableSectionColors(containerColor, headerColor)
}

private const val CHEVRON_OPEN_DEGREES = 180f
private val DefaultContentPadding = PaddingValues(Spacing.L)

/**
 * A titled section that opens and closes, like an FAQ answer or optional details. The state is the caller's:
 * [expanded] shows [content], and tapping the header calls [onExpandedChange] with the opposite value. Screen readers
 * hear "Expanded" or "Collapsed".
 */
@Composable
fun ExpandableSection(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingIcon: Painter? = null,
    expanded: Boolean = false,
    onExpandedChange: (Boolean) -> Unit,
    chevronPosition: ChevronPosition = ChevronPosition.End,
    style: SectionStyle = SectionStyle.Plain,
    showDivider: Boolean = false,
    colors: ExpandableSectionColors = ExpandableSectionDefaults.colors(),
    titleStyle: TextStyle? = null,
    contentPadding: PaddingValues? = null,
    shape: Shape? = null,
    content: (@Composable () -> Unit)?,
) {
    val scheme = MaterialTheme.colorScheme
    val padding = contentPadding ?: DefaultContentPadding
    val direction = LocalLayoutDirection.current
    val start = padding.calculateStartPadding(direction)
    val end = padding.calculateEndPadding(direction)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape ?: if (style == SectionStyle.Plain) RectangleShape else ShapeTokens.Large,
        color = colors.containerColor.takeOrElse { if (style == SectionStyle.Card) scheme.surfaceContainerLow else scheme.surface },
        shadowElevation = if (style == SectionStyle.Card) Elevation.Level1 else Elevation.Level0,
        border = if (style == SectionStyle.Outlined) BorderStroke(DefaultBorderWidth, scheme.outlineVariant) else null,
    ) {
        Column {
            ExpandableHeader(title, subtitle, leadingIcon, expanded, onExpandedChange, chevronPosition, colors.headerColor, titleStyle, PaddingValues(start = start, end = end))
            AnimatedVisibility(expanded) {
                Box(Modifier.fillMaxWidth().padding(start = start, end = end, bottom = padding.calculateBottomPadding())) {
                    CompositionLocalProvider(LocalContentColor provides scheme.onSurfaceVariant, LocalTextStyle provides MaterialTheme.typography.bodyMedium) { content?.invoke() }
                }
            }
            if (showDivider) Separator()
        }
    }
}

@Composable
private fun ExpandableHeader(
    title: String,
    subtitle: String?,
    leadingIcon: Painter?,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    chevronPosition: ChevronPosition,
    headerColor: Color,
    titleStyle: TextStyle?,
    horizontalPadding: PaddingValues,
) {
    val scheme = MaterialTheme.colorScheme
    val rotation = animateFloatAsState(if (expanded) CHEVRON_OPEN_DEGREES else 0f)
    val stateText = stringResource(if (expanded) Res.string.common_expanded else Res.string.common_collapsed)
    val chevron: @Composable () -> Unit = {
        Icon(AppIcons.ExpandMore, contentDescription = null, modifier = Modifier.graphicsLayer { rotationZ = rotation.value }, tint = scheme.onSurfaceVariant)
    }
    Row(
        Modifier.fillMaxWidth()
            .clickable(role = Role.Button) { onExpandedChange(!expanded) }
            .semantics { stateDescription = stateText }
            .padding(horizontalPadding)
            .padding(vertical = Spacing.M),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.M),
    ) {
        if (chevronPosition == ChevronPosition.Start) chevron()
        leadingIcon?.let { Icon(it, contentDescription = null, tint = scheme.onSurfaceVariant) }
        Column(Modifier.weight(1f)) {
            Text(title, color = headerColor.takeOrElse { scheme.onSurface }, style = titleStyle ?: MaterialTheme.typography.titleMedium)
            subtitle?.let { Text(it, color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium) }
        }
        if (chevronPosition == ChevronPosition.End) chevron()
    }
}

private const val SAMPLE_ANSWER = "Cancel up to 48 hours before the start for a full refund. After that, 50% is refunded."

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun ExpandableSectionStylesPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        SectionStyle.entries.forEach { style ->
            ExpandableSection(title = "Cancellation policy", subtitle = style.name, expanded = true, onExpandedChange = {}, style = style) { Text(SAMPLE_ANSWER) }
        }
    }
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun ExpandableSectionCollapsedPreview() {
    var open by remember { mutableStateOf(false) }
    Column {
        ExpandableSection(title = "What's included", leadingIcon = AppIcons.Info, expanded = open, onExpandedChange = { open = it }, showDivider = true) { Text(SAMPLE_ANSWER) }
        ExpandableSection(title = "Meeting point", chevronPosition = ChevronPosition.Start, onExpandedChange = {}, showDivider = true) { Text(SAMPLE_ANSWER) }
    }
}