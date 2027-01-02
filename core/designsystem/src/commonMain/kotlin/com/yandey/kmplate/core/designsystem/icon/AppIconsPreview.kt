package com.yandey.kmplate.core.designsystem.icon

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.yandey.kmplate.core.designsystem.generated.resources.Res
import com.yandey.kmplate.core.designsystem.generated.resources.allDrawableResources
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.Spacing
import org.jetbrains.compose.resources.painterResource

private val CellWidth = 120.dp

/** Every icon with its name in [AppIcons]: Android Studio's Resource Manager doesn't show composeResources. A new icon shows up by itself. */
@Preview(widthDp = 800)
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun AppIconsPreview() {
    FlowRow(
        modifier = Modifier.padding(Spacing.M),
        verticalArrangement = Arrangement.spacedBy(Spacing.M),
    ) {
        Res.allDrawableResources.entries.sortedBy { it.key }.forEach { (file, icon) ->
            Column(Modifier.widthIn(min = CellWidth), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(painterResource(icon), contentDescription = null)
                Text(iconName(file), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
            }
        }
    }
}

/** `ic_arrow_back` is `ArrowBack`, the way [AppIcons] names them. */
private fun iconName(file: String) = file.removePrefix("ic_").split('_').joinToString("") { word -> word.replaceFirstChar(Char::uppercase) }