package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonShapes
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonColors
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.takeOrElse
import com.yandey.kmplate.core.designsystem.theme.Spacing

private const val MAX_LABEL_LINES = 2
private const val MAX_LARGE_LABEL_SIZE = 1.3f
private val LargeLabel = 20.sp

/**
 * PillButton and BoxButton: one M3 Expressive Button (or ToggleButton when [checked] is set) whose colors, elevation
 * and border come from [style], and whose size tokens come from [size]. Expressive toggles morph: a round button turns
 * square when checked, a square one turns round; both morph when pressed.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun TextButtonCore(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier,
    boxShaped: Boolean,
    style: ButtonStyle,
    size: ComponentSize,
    leadingIcon: Painter?,
    trailingIcon: Painter?,
    checked: Boolean?,
    enabled: Boolean,
    colors: ComponentColors,
    textStyle: TextStyle?,
    contentPadding: PaddingValues?,
    iconSize: Dp,
    iconSpacing: Dp,
    shape: Shape?,
    elevation: Dp,
    border: BorderStroke?,
) {
    val tokens = size.buttonTokens
    val scheme = MaterialTheme.colorScheme
    val roundShape = CircleShape
    val boxShape = RoundedCornerShape(tokens.boxRadius)
    val baseShape = shape ?: if (boxShaped) boxShape else roundShape
    val checkedShape = shape ?: if (boxShaped) roundShape else boxShape
    val pressedShape = RoundedCornerShape(tokens.pressedRadius)
    val styleElevation = elevation.takeOrElse { if (style == ButtonStyle.Elevated) ElevatedStyleElevation else 0.dp }
    val buttonElevation = ButtonDefaults.buttonElevation(styleElevation, styleElevation, styleElevation, styleElevation, 0.dp)
    val resolvedBorder = border ?: scheme.styleBorder(style == ButtonStyle.Outlined, enabled)
    val padding = contentPadding ?: PaddingValues(horizontal = tokens.padding, vertical = Spacing.Xs)
    val sizedModifier = modifier.heightIn(min = tokens.height).widthIn(min = ButtonMinWidth)
    val content: @Composable RowScope.() -> Unit = {
        ButtonContent(
            text,
            leadingIcon,
            trailingIcon,
            iconSize.takeOrElse { tokens.iconSize },
            iconSpacing.takeOrElse { tokens.gap },
            textStyle ?: tokens.textStyle(MaterialTheme.typography),
        )
    }

    if (checked == null) {
        val active = style.colors(scheme, null).override(colors)
        Button(
            onClick = onClick,
            shapes = ButtonShapes(shape = baseShape, pressedShape = pressedShape),
            modifier = sizedModifier,
            enabled = enabled,
            colors = ButtonColors(active.container, active.content, scheme.disabledContainer(active.container), scheme.disabledContent()),
            elevation = buttonElevation,
            border = resolvedBorder,
            contentPadding = padding,
        ) { content() }
    } else {
        val on = style.colors(scheme, true).override(colors)
        val off = style.colors(scheme, false).override(colors)
        ToggleButton(
            checked = checked,
            onCheckedChange = { onClick() },
            modifier = sizedModifier,
            enabled = enabled,
            shapes = ToggleButtonDefaults.shapes(shape = baseShape, pressedShape = pressedShape, checkedShape = checkedShape),
            colors = ToggleButtonColors(
                containerColor = off.container,
                contentColor = off.content,
                disabledContainerColor = scheme.disabledContainer(off.container),
                disabledContentColor = scheme.disabledContent(),
                checkedContainerColor = on.container,
                checkedContentColor = on.content,
            ),
            elevation = buttonElevation,
            border = resolvedBorder,
            contentPadding = padding,
        ) { content() }
    }
}

@Composable
private fun RowScope.ButtonContent(
    text: String,
    leadingIcon: Painter?,
    trailingIcon: Painter?,
    iconSize: Dp,
    iconSpacing: Dp,
    textStyle: TextStyle,
) {
    if (leadingIcon != null) {
        Icon(painter = leadingIcon, contentDescription = null, modifier = Modifier.size(iconSize))
        Spacer(Modifier.width(iconSpacing))
    }
    // A long label or a large text wraps, and the button grows. weight keeps the trailing icon visible beside it.
    // The labels of the large buttons are easy to read as they are; at twice their size, one word would be wider than a phone.
    LimitedTextSize(if (textStyle.fontSize >= LargeLabel) MAX_LARGE_LABEL_SIZE else Float.MAX_VALUE) {
        Text(
            text = text,
            style = textStyle,
            textAlign = TextAlign.Center,
            maxLines = MAX_LABEL_LINES,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
    }
    if (trailingIcon != null) {
        Spacer(Modifier.width(iconSpacing))
        Icon(painter = trailingIcon, contentDescription = null, modifier = Modifier.size(iconSize))
    }
}