package com.yandey.kmplate.feature.reminders.presentation.home

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.designsystem.component.CircleIconButton
import com.yandey.kmplate.core.designsystem.component.ListRow
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.presentation.image.RemoteImage
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.Res
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.reminders_picture
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.reminders_picture_add
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.reminders_picture_change
import com.yandey.kmplate.feature.reminders.presentation.generated.resources.reminders_picture_remove
import org.jetbrains.compose.resources.stringResource

private val PictureSize = 56.dp

/** The picture the notification will show. A tap picks one, or another one. */
@Composable
internal fun ReminderPicture(picture: LocalFile?, onEvent: (RemindersHomeUiEvent) -> Unit) {
    ListRow(
        headline = stringResource(Res.string.reminders_picture),
        supportingText = stringResource(if (picture == null) Res.string.reminders_picture_add else Res.string.reminders_picture_change),
        leadingContent = { RemoteImage(picture?.path, contentDescription = null, Modifier.size(PictureSize)) },
        trailingContent = picture?.let {
            {
                CircleIconButton(
                    icon = AppIcons.Close,
                    contentDescription = stringResource(Res.string.reminders_picture_remove),
                    onClick = { onEvent(RemindersHomeUiEvent.RemovePicture) },
                )
            }
        },
        onClick = { onEvent(RemindersHomeUiEvent.PickPicture) },
        modifier = Modifier.fillMaxWidth(),
    )
}