package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.takeOrElse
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
    // Fully qualified: this file's BottomSheetDefaults (named by the spec) shadows M3's.
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        // The one place every way of closing asks, also one a later Material version adds.
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded, confirmValueChange = { dismissible || it != SheetValue.Hidden }),
        sheetGesturesEnabled = dismissible,
        shape = shape ?: androidx.compose.material3.BottomSheetDefaults.ExpandedShape,
        containerColor = colors.containerColor.takeOrElse { androidx.compose.material3.BottomSheetDefaults.ContainerColor },
        scrimColor = scrimColor.takeOrElse { scheme.scrim }.copy(alpha = scrimOpacity.coerceIn(0f, 1f)),
        dragHandle = if (showDragHandle && dismissible) ({ androidx.compose.material3.BottomSheetDefaults.DragHandle() }) else null,
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = dismissible, shouldDismissOnClickOutside = dismissible),
    ) {
        SheetColoredNavigationBar()
        content()
    }
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun BottomSheetContentPreview() {
    // A preview can't show the sheet window, so it shows the content the sheet hosts.
    Column(Modifier.padding(bottom = Spacing.L)) {
        ListRow(headline = "Share trip", leadingContent = { Icon(AppIcons.Share, contentDescription = null) }, onClick = {})
        ListRow(headline = "Copy link", leadingContent = { Icon(AppIcons.Link, contentDescription = null) }, onClick = {})
        ListRow(headline = "Delete", leadingContent = { Icon(AppIcons.Delete, contentDescription = null) }, onClick = {})
    }
}