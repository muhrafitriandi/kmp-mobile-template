package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.takeOrElse
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.Spacing
import com.yandey.kmplate.core.designsystem.theme.StateOpacity

/** Box: a bordered cell. Underline: a line under each cell. Filled: a tinted cell with an underline. */
public enum class CodeInputStyle { Box, Underline, Filled }

/**
 * Color overrides for [CodeInput]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property focusedColor The focused color.
 * @property containerColor The container color.
 * @property textColor The text color.
 */
@Immutable
public data class CodeInputColors(
    val focusedColor: Color = Color.Unspecified,
    val containerColor: Color = Color.Unspecified,
    val textColor: Color = Color.Unspecified,
)

/** Default values for [CodeInput]. */
public object CodeInputDefaults {
    /** [CodeInputColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    public fun colors(
        focusedColor: Color = Color.Unspecified,
        containerColor: Color = Color.Unspecified,
        textColor: Color = Color.Unspecified,
    ): CodeInputColors = CodeInputColors(focusedColor, containerColor, textColor)
}

/**
 * Enters a short code from SMS or email, one cell per character, up to [length]. The cell that takes the next
 * character is highlighted while the field has focus. [masked] shows dots instead of the characters.
 */
@Composable
public fun CodeInput(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    length: Int = 6,
    style: CodeInputStyle = CodeInputStyle.Box,
    masked: Boolean = false,
    isError: Boolean = false,
    enabled: Boolean = true,
    imeAction: ImeAction = ImeAction.Default,
    onImeAction: (() -> Unit)? = null,
    cellSize: Dp = Dp.Unspecified,
    spacing: Dp = Dp.Unspecified,
    shape: Shape? = null,
    colors: CodeInputColors = CodeInputDefaults.colors(),
    textStyle: TextStyle? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val code = value.take(length)
    val (fieldValue, setFieldValue) = rememberTextFieldValue(code)
    BasicTextField(
        value = fieldValue,
        onValueChange = { new ->
            val limited = if (new.text.length > length) new.copy(text = new.text.take(length)) else new
            setFieldValue(limited)
            if (limited.text != code) onValueChange(limited.text)
        },
        modifier = modifier,
        enabled = enabled,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = imeAction),
        keyboardActions = imeKeyboardActions(onImeAction),
        interactionSource = interactionSource,
        decorationBox = { innerTextField ->
            Box {
                Cells(code, length, if (focused) minOf(code.length, length - 1) else -1, style, masked, isError, enabled, cellSize, spacing, shape, colors, textStyle)
                // The real text field stays in the tree for input, cursor and semantics; the cells draw the characters.
                Box(Modifier.matchParentSize().alpha(0f)) { innerTextField() }
            }
        },
    )
}

@Composable
private fun Cells(
    code: String,
    length: Int,
    focusIndex: Int,
    style: CodeInputStyle,
    masked: Boolean,
    isError: Boolean,
    enabled: Boolean,
    cellSize: Dp,
    spacing: Dp,
    shape: Shape?,
    colors: CodeInputColors,
    textStyle: TextStyle?,
) {
    val scheme = MaterialTheme.colorScheme
    val look = CellLook(
        style = style,
        size = cellSize.takeOrElse { DefaultCellSize },
        shape = cellShape(style, shape ?: RoundedCornerShape(DefaultCornerRadius)),
        container = colors.containerColor.takeOrElse { if (style == CodeInputStyle.Filled) scheme.surfaceContainerHighest else Color.Transparent },
        accent = if (isError) scheme.error else colors.focusedColor.takeOrElse { scheme.primary },
        idleLine = scheme.idleLineColor(style, enabled, isError),
        textStyle = (textStyle ?: MaterialTheme.typography.headlineSmall).copy(textAlign = TextAlign.Center),
        textColor = if (enabled) colors.textColor.takeOrElse { scheme.onSurface } else scheme.onSurface.copy(alpha = StateOpacity.DISABLED_CONTENT),
        emphasized = isError,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(spacing.takeOrElse { DefaultSpacing })) {
        repeat(length) { index ->
            val char = code.getOrNull(index)
            CodeCell(text = char?.let { if (masked) MASK_CHAR else it.toString() }, focused = index == focusIndex && enabled, look = look)
        }
    }
}

/** What every cell shares; only the character and focus differ per cell. */
private class CellLook(
    val style: CodeInputStyle,
    val size: Dp,
    val shape: Shape,
    val container: Color,
    val accent: Color,
    val idleLine: Color,
    val textStyle: TextStyle,
    val textColor: Color,
    val emphasized: Boolean,
)

@Composable
private fun CodeCell(
    text: String?,
    focused: Boolean,
    look: CellLook,
) {
    val lineColor = if (focused) look.accent else look.idleLine
    val lineWidth = if (focused || look.emphasized) FocusedLineWidth else LineWidth
    val frame = if (look.style == CodeInputStyle.Box) {
        Modifier.border(lineWidth, lineColor, look.shape)
    } else {
        Modifier.drawBehind {
            val stroke = lineWidth.toPx()
            drawLine(lineColor, Offset(0f, size.height - stroke / 2), Offset(size.width, size.height - stroke / 2), stroke)
        }
    }
    Box(Modifier.size(width = look.size, height = look.size * CELL_HEIGHT_RATIO).background(look.container, look.shape).then(frame), contentAlignment = Alignment.Center) {
        when {
            text != null -> Text(text, style = look.textStyle, color = look.textColor)
            focused -> Box(Modifier.width(CaretWidth).height(look.size * CARET_HEIGHT_RATIO).background(look.accent))
        }
    }
}

private fun cellShape(style: CodeInputStyle, cornerShape: Shape): Shape = when (style) {
    CodeInputStyle.Box -> cornerShape
    CodeInputStyle.Underline -> RectangleShape
    CodeInputStyle.Filled -> cornerShape.topOnly()
}

/** The cell outline when the cell isn't the focused one. */
private fun ColorScheme.idleLineColor(
    style: CodeInputStyle,
    enabled: Boolean,
    isError: Boolean,
): Color = when {
    !enabled -> onSurface.copy(alpha = StateOpacity.DISABLED_CONTENT)
    isError -> error
    style == CodeInputStyle.Box -> outline
    else -> onSurfaceVariant
}

/** The Filled style rounds only the top corners, like a filled text field. */
private fun Shape.topOnly(): Shape = if (this is RoundedCornerShape) copy(bottomStart = CornerSize(0.dp), bottomEnd = CornerSize(0.dp)) else this

private const val MASK_CHAR = "•"
private const val CELL_HEIGHT_RATIO = 1.15f
private const val CARET_HEIGHT_RATIO = 0.45f
private val DefaultCellSize = 48.dp
private val DefaultSpacing = 8.dp
private val DefaultCornerRadius = 8.dp
private val LineWidth = 1.dp
private val FocusedLineWidth = 2.dp
private val CaretWidth = 2.dp

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun CodeInputStatesPreview() {
    Column(Modifier.padding(Spacing.L).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
        CodeInputStyle.entries.forEach { style -> CodeInput(value = "123", onValueChange = {}, style = style) }
        CodeInput(value = "1234", onValueChange = {}, length = 4, masked = true)
        CodeInput(value = "12345", onValueChange = {}, isError = true)
        CodeInput(value = "12", onValueChange = {}, enabled = false)
    }
}