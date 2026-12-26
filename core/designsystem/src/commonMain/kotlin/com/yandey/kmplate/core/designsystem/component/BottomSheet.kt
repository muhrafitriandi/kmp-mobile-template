package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.layout.SheetColoredNavigationBar
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.Spacing

/**
 * Color overrides for [BottomSheet]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property containerColor The sheet's color.
 */
@Immutable
data class BottomSheetColors(val containerColor: Color = Color.Unspecified)

/** Default values for [BottomSheet]. */
object BottomSheetDefaults {
    /** [BottomSheetColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    fun colors(containerColor: Color = Color.Unspecified): BottomSheetColors = BottomSheetColors(containerColor)
}

/** M3's scrim strength, as in the spec (32 %). */
private const val DEFAULT_SCRIM_OPACITY = 0.32f
private const val DRAG_HANDLE_ALPHA = 0.4f

/**
 * Secondary content or actions anchored to the bottom of the screen, over a scrim (M3 ModalBottomSheet). It is open
 * while it is in the composition (like PopupMenu): show it behind `if (open)` and close it in [onDismissRequest], which
 * runs on a swipe down, a tap on the scrim or back. With [dismissible] false none of those close it and there is no drag
 * handle: only its content can. [skipPartiallyExpanded] opens tall content in full instead of at half the screen.
 * [scrimOpacity] (0..1) applies to [scrimColor].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    showDragHandle: Boolean = true,
    dismissible: Boolean = true,
    skipPartiallyExpanded: Boolean = false,
    colors: BottomSheetColors = BottomSheetDefaults.colors(),
    scrimColor: Color = Color.Unspecified,
    scrimOpacity: Float = DEFAULT_SCRIM_OPACITY,
    shape: Shape? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val sheetShape = shape ?: androidx.compose.material3.BottomSheetDefaults.ExpandedShape
    val container = colors.containerColor.takeOrElse { androidx.compose.material3.BottomSheetDefaults.ContainerColor }
    val dragHandle: (@Composable () -> Unit)? = if (showDragHandle &&
        dismissible
    ) {
        ({ androidx.compose.material3.BottomSheetDefaults.DragHandle(color = scheme.onSurfaceVariant.copy(alpha = DRAG_HANDLE_ALPHA)) })
    } else {
        null
    }
    if (LocalInspectionMode.current) {
        PreviewSheet(sheetShape, container, dragHandle, modifier, content)
        return
    }
    // Fully qualified: this file's BottomSheetDefaults (named by the spec) shadows M3's.
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        // The one place every way of closing asks, also one a later Material version adds.
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded, confirmValueChange = { dismissible || it != SheetValue.Hidden }),
        sheetGesturesEnabled = dismissible,
        shape = sheetShape,
        containerColor = container,
        scrimColor = scrimColor.takeOrElse { scheme.scrim }.copy(alpha = scrimOpacity.coerceIn(0f, 1f)),
        dragHandle = dragHandle,
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = dismissible, shouldDismissOnClickOutside = dismissible),
    ) {
        SheetColoredNavigationBar()
        content()
    }
}

/** The open sheet in place. A preview shows only the first frame, and there the real sheet is still below the screen. */
@Composable
private fun PreviewSheet(
    shape: Shape,
    containerColor: Color,
    dragHandle: (@Composable () -> Unit)?,
    modifier: Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(modifier.fillMaxWidth(), shape = shape, color = containerColor) {
        Column {
            dragHandle?.let { Box(Modifier.align(Alignment.CenterHorizontally)) { it() } }
            content()
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun BottomSheetContentPreview() {
    BottomSheet(onDismissRequest = {}) {
        Column(Modifier.padding(bottom = Spacing.L)) {
            ListRow(headline = "Share trip", leadingContent = { Icon(AppIcons.Share, contentDescription = null) }, onClick = {})
            ListRow(headline = "Copy link", leadingContent = { Icon(AppIcons.Link, contentDescription = null) }, onClick = {})
            ListRow(headline = "Delete", leadingContent = { Icon(AppIcons.Delete, contentDescription = null) }, onClick = {})
        }
    }
}