package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeExtendedFloatingActionButton
import androidx.compose.material3.LargeFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumExtendedFloatingActionButton
import androidx.compose.material3.MediumFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.takeOrElse
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.Spacing

/** The M3 floating action button sizes. */
public enum class FloatingButtonSize { Regular, Medium, Large }

/** Container/content pairs: Primary = primaryContainer, …, Surface = surfaceContainerHigh with primary content. */
public enum class FloatingButtonColor { Primary, Secondary, Tertiary, Surface }

internal data class FloatingButtonTokens(
    val iconSize: Dp,
    val radius: Dp,
)

internal val FloatingButtonSize.tokens: FloatingButtonTokens
    get() = when (this) {
        FloatingButtonSize.Regular -> FloatingButtonTokens(24.dp, 16.dp)
        FloatingButtonSize.Medium -> FloatingButtonTokens(28.dp, 20.dp)
        FloatingButtonSize.Large -> FloatingButtonTokens(36.dp, 28.dp)
    }

private fun FloatingButtonColor.colors(scheme: ColorScheme): StyleColors = with(scheme) {
    when (this@colors) {
        FloatingButtonColor.Primary -> StyleColors(primaryContainer, onPrimaryContainer)
        FloatingButtonColor.Secondary -> StyleColors(secondaryContainer, onSecondaryContainer)
        FloatingButtonColor.Tertiary -> StyleColors(tertiaryContainer, onTertiaryContainer)
        FloatingButtonColor.Surface -> StyleColors(surfaceContainerHigh, primary)
    }
}

/**
 * The screen's primary action (M3 FAB in three sizes). With [text] it becomes an extended FAB, and [expanded] shows or
 * hides the label (collapse it while the content scrolls). [contentDescription] is the accessible name; [text] when null.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
public fun FloatingButton(
    icon: Painter,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: String? = null,
    expanded: Boolean = true,
    size: FloatingButtonSize = FloatingButtonSize.Regular,
    color: FloatingButtonColor = FloatingButtonColor.Primary,
    colors: ComponentColors = FloatingButtonDefaults.colors(),
    iconSize: Dp = Dp.Unspecified,
    shape: Shape? = null,
    elevation: Dp = Dp.Unspecified,
) {
    val tokens = size.tokens
    val resolved = color.colors(MaterialTheme.colorScheme).override(colors)
    val resolvedShape = shape ?: RoundedCornerShape(tokens.radius)
    val fabElevation = if (elevation.isSpecified) {
        FloatingActionButtonDefaults.elevation(elevation, elevation, elevation, elevation)
    } else {
        FloatingActionButtonDefaults.elevation()
    }
    // M3 clears the label's semantics, so the button carries the name itself, expanded or not.
    val name = contentDescription ?: text
    val labelled = modifier.semantics { if (name != null) this.contentDescription = name }
    val iconContent: @Composable () -> Unit = {
        Icon(painter = icon, contentDescription = null, modifier = Modifier.size(iconSize.takeOrElse { tokens.iconSize }))
    }
    if (text == null) {
        val (container, content) = resolved
        when (size) {
            FloatingButtonSize.Regular -> FloatingActionButton(onClick, labelled, resolvedShape, container, content, fabElevation, content = iconContent)
            FloatingButtonSize.Medium -> MediumFloatingActionButton(onClick, labelled, resolvedShape, container, content, fabElevation, content = iconContent)
            FloatingButtonSize.Large -> LargeFloatingActionButton(onClick, labelled, resolvedShape, container, content, fabElevation, content = iconContent)
        }
    } else {
        val label: @Composable () -> Unit = { Text(text = text, maxLines = 1) }
        val (container, content) = resolved
        when (size) {
            FloatingButtonSize.Regular -> ExtendedFloatingActionButton(label, iconContent, onClick, labelled, expanded, resolvedShape, container, content, fabElevation)
            FloatingButtonSize.Medium -> MediumExtendedFloatingActionButton(label, iconContent, onClick, labelled, expanded, resolvedShape, container, content, fabElevation)
            FloatingButtonSize.Large -> LargeExtendedFloatingActionButton(label, iconContent, onClick, labelled, expanded, resolvedShape, container, content, fabElevation)
        }
    }
}

/** Default values for [FloatingButton]. */
public object FloatingButtonDefaults {
    /** [ComponentColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    public fun colors(containerColor: Color = Color.Unspecified, contentColor: Color = Color.Unspecified): ComponentColors = ComponentColors(containerColor, contentColor)
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun FloatingButtonSizesPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        FloatingButtonSize.entries.forEach { FloatingButton(icon = AppIcons.Add, contentDescription = it.name, onClick = {}, size = it) }
    }
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun FloatingButtonColorsPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        FloatingButtonColor.entries.forEach { FloatingButton(icon = AppIcons.Edit, contentDescription = it.name, onClick = {}, color = it) }
    }
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun FloatingButtonExtendedPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        FloatingButton(icon = AppIcons.Edit, contentDescription = "Compose", onClick = {}, text = "Compose")
        FloatingButton(icon = AppIcons.Edit, contentDescription = "Compose", onClick = {}, text = "Compose", expanded = false)
    }
}