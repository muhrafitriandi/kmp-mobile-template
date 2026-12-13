package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.yandey.kmplate.core.designsystem.generated.resources.Res
import com.yandey.kmplate.core.designsystem.generated.resources.cd_clear_search
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.ShapeTokens
import com.yandey.kmplate.core.designsystem.theme.Spacing
import com.yandey.kmplate.core.designsystem.theme.StateOpacity
import org.jetbrains.compose.resources.stringResource

/** What sits at the end of a SearchField: nothing, a clear button (while there is a query), an account avatar or a mic. */
public enum class SearchTrailing { None, Clear, Avatar, Mic }

/**
 * Color overrides for [SearchField]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property containerColor The container color.
 * @property contentColor The content color.
 */
@Immutable
public data class SearchFieldColors(
    val containerColor: Color = Color.Unspecified,
    val contentColor: Color = Color.Unspecified,
)

/** Default values for [SearchField]. */
public object SearchFieldDefaults {
    /** [SearchFieldColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    public fun colors(containerColor: Color = Color.Unspecified, contentColor: Color = Color.Unspecified): SearchFieldColors = SearchFieldColors(containerColor, contentColor)
}

/**
 * A compact search input in a pill for the top of a list or screen. The expanded search view with results is the
 * screen's job. Avatar and Mic are visual markers here; the screen puts its own actions next to the field.
 * Set the height with `modifier = Modifier.height(…)` (default 56 dp).
 */
@Composable
public fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    leadingIcon: Painter? = AppIcons.Search,
    trailing: SearchTrailing = SearchTrailing.None,
    style: InputFieldStyle = InputFieldStyle.Filled,
    enabled: Boolean = true,
    colors: SearchFieldColors = SearchFieldDefaults.colors(),
    textStyle: TextStyle? = null,
    shape: Shape? = null,
    border: BorderStroke? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val outlined = style == InputFieldStyle.Outlined
    val disabledContent = scheme.onSurface.copy(alpha = StateOpacity.DISABLED_CONTENT)
    val content = if (enabled) colors.contentColor.takeOrElse { scheme.onSurface } else disabledContent
    val frame = SearchFrame(
        shape = shape ?: ShapeTokens.Full,
        container = if (enabled) {
            colors.containerColor.takeOrElse {
                if (outlined) Color.Transparent else scheme.surfaceContainerHigh
            }
        } else {
            scheme.onSurface.copy(alpha = DISABLED_CONTAINER_ALPHA)
        },
        border = searchBorder(focused, border, outlined),
        muted = if (enabled) scheme.onSurfaceVariant else disabledContent,
    )
    val resolvedTextStyle = (textStyle ?: MaterialTheme.typography.bodyLarge).copy(color = content)
    val (fieldValue, setFieldValue) = rememberTextFieldValue(query)
    BasicTextField(
        value = fieldValue,
        onValueChange = { new ->
            setFieldValue(new)
            if (new.text != query) onQueryChange(new.text)
        },
        modifier = modifier.defaultMinSize(minHeight = DefaultHeight),
        enabled = enabled,
        singleLine = true,
        textStyle = resolvedTextStyle,
        cursorBrush = SolidColor(scheme.primary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        interactionSource = interactionSource,
        decorationBox = { innerTextField ->
            Row(
                Modifier
                    .background(frame.container, frame.shape)
                    .then(if (frame.border != null) Modifier.border(frame.border, frame.shape) else Modifier)
                    .padding(horizontal = Spacing.L),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.L),
            ) {
                if (leadingIcon != null) Icon(leadingIcon, contentDescription = null, tint = frame.muted)
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty() && placeholder != null) Text(placeholder, style = resolvedTextStyle.copy(color = frame.muted), maxLines = 1)
                    innerTextField()
                }
                TrailingContent(trailing, query.isNotEmpty(), enabled, frame.muted) { onQueryChange("") }
            }
        },
    )
}

private class SearchFrame(
    val shape: Shape,
    val container: Color,
    val border: BorderStroke?,
    val muted: Color,
)

/** Focus draws a 2 dp primary outline; otherwise the override, or Outlined's 1 dp outline. */
@Composable
private fun searchBorder(
    focused: Boolean,
    border: BorderStroke?,
    outlined: Boolean,
): BorderStroke? = when {
    focused -> BorderStroke(FocusedBorderWidth, MaterialTheme.colorScheme.primary)
    border != null -> border
    outlined -> BorderStroke(BorderWidth, MaterialTheme.colorScheme.outline)
    else -> null
}

@Composable
private fun TrailingContent(
    trailing: SearchTrailing,
    hasQuery: Boolean,
    enabled: Boolean,
    tint: Color,
    onClear: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    when (trailing) {
        SearchTrailing.None -> Unit

        SearchTrailing.Clear -> if (hasQuery) {
            IconButton(onClick = onClear, enabled = enabled) {
                Icon(AppIcons.Close, contentDescription = stringResource(Res.string.cd_clear_search), tint = tint)
            }
        }

        SearchTrailing.Avatar -> Box(Modifier.size(AvatarSize).background(scheme.primaryContainer, ShapeTokens.Full), contentAlignment = Alignment.Center) {
            Icon(AppIcons.Person, contentDescription = null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(AvatarIconSize))
        }

        SearchTrailing.Mic -> Icon(AppIcons.Mic, contentDescription = null, tint = tint)
    }
}

private const val DISABLED_CONTAINER_ALPHA = 0.04f
private val DefaultHeight = 56.dp
private val BorderWidth = 1.dp
private val FocusedBorderWidth = 2.dp
private val AvatarSize = 30.dp
private val AvatarIconSize = 20.dp

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun SearchFieldStatesPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        SearchField(query = "", onQueryChange = {}, placeholder = "Search", modifier = Modifier.fillMaxWidth())
        SearchField(query = "Hiking", onQueryChange = {}, trailing = SearchTrailing.Clear, modifier = Modifier.fillMaxWidth())
        SearchField(query = "", onQueryChange = {}, placeholder = "Search", trailing = SearchTrailing.Avatar, style = InputFieldStyle.Outlined, modifier = Modifier.fillMaxWidth())
        SearchField(query = "", onQueryChange = {}, placeholder = "Search", trailing = SearchTrailing.Mic, modifier = Modifier.fillMaxWidth().height(40.dp))
        SearchField(query = "Disabled", onQueryChange = {}, enabled = false, modifier = Modifier.fillMaxWidth())
    }
}