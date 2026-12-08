package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButtonColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedIconToggleButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.takeOrElse

/**
 * CircleIconButton and SquareIconButton. Every style goes through M3's outlined icon button, because it is the one
 * variant that takes a container color *and* an optional border; the style decides both (`spec.tokens.styles`).
 * Toggles morph like the text buttons: round turns square when checked, square turns round.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun IconButtonCore(
    icon: Painter,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier,
    boxShaped: Boolean,
    style: IconButtonStyle,
    size: ComponentSize,
    width: IconButtonWidth,
    checked: Boolean?,
    enabled: Boolean,
    colors: ComponentColors,
    iconSize: Dp,
    shape: Shape?,
    border: BorderStroke?,
) {
    val tokens = size.iconButtonTokens
    val scheme = MaterialTheme.colorScheme
    val boxShape = RoundedCornerShape(tokens.boxRadius)
    val baseShape = shape ?: if (boxShaped) boxShape else CircleShape
    val checkedShape = shape ?: if (boxShaped) CircleShape else boxShape
    val pressedShape = RoundedCornerShape(tokens.pressedRadius)
    val resolvedBorder = border ?: scheme.styleBorder(style == IconButtonStyle.Outlined, enabled)
    // M3's 48 dp touch target around the smaller sizes; outermost, so the explicit size below can't shrink it.
    val sizedModifier = modifier.minimumInteractiveComponentSize().size(width = tokens.width(width), height = tokens.height)
    val content: @Composable () -> Unit = {
        Icon(painter = icon, contentDescription = contentDescription, modifier = Modifier.size(iconSize.takeOrElse { tokens.iconSize }))
    }

    if (checked == null) {
        val active = style.colors(scheme, null).override(colors)
        OutlinedIconButton(
            onClick = onClick,
            shapes = IconButtonDefaults.shapes(shape = baseShape, pressedShape = pressedShape),
            modifier = sizedModifier,
            enabled = enabled,
            colors = IconButtonColors(active.container, active.content, scheme.disabledContainer(active.container), scheme.disabledContent()),
            border = resolvedBorder,
            content = content,
        )
    } else {
        val on = style.colors(scheme, true).override(colors)
        val off = style.colors(scheme, false).override(colors)
        OutlinedIconToggleButton(
            checked = checked,
            onCheckedChange = { onClick() },
            shapes = IconButtonDefaults.toggleableShapes(shape = baseShape, pressedShape = pressedShape, checkedShape = checkedShape),
            modifier = sizedModifier,
            enabled = enabled,
            colors = IconToggleButtonColors(
                containerColor = off.container,
                contentColor = off.content,
                disabledContainerColor = scheme.disabledContainer(off.container),
                disabledContentColor = scheme.disabledContent(),
                checkedContainerColor = on.container,
                checkedContentColor = on.content,
            ),
            border = resolvedBorder,
            content = content,
        )
    }
}