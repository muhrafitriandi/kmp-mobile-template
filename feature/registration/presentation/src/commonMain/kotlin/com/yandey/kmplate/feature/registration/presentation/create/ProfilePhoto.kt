package com.yandey.kmplate.feature.registration.presentation.create

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yandey.kmplate.core.designsystem.component.FileAttachment
import com.yandey.kmplate.core.designsystem.component.ListRow
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.presentation.image.RemoteImage
import com.yandey.kmplate.feature.registration.presentation.generated.resources.Res
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_photo
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_photo_add
import com.yandey.kmplate.feature.registration.presentation.generated.resources.registration_photo_change
import org.jetbrains.compose.resources.stringResource

private val PhotoSize = 56.dp

/** The photo itself, and below it how far its upload is, with a way to repeat or remove it. */
@Composable
internal fun ProfilePhoto(photo: PhotoUpload?, onEvent: (CreateProfileUiEvent) -> Unit) {
    ListRow(
        headline = stringResource(Res.string.registration_photo),
        supportingText = stringResource(if (photo == null) Res.string.registration_photo_add else Res.string.registration_photo_change),
        leadingContent = {
            RemoteImage(photo?.file?.path, contentDescription = null, Modifier.size(PhotoSize), shape = CircleShape, fallback = AppIcons.Person)
        },
        onClick = { onEvent(CreateProfileUiEvent.PickPhoto) },
        modifier = Modifier.fillMaxWidth(),
    )
    if (photo != null) {
        FileAttachment(
            fileName = photo.file.name,
            sizeBytes = photo.file.sizeBytes,
            state = photo.state,
            progress = photo.progress,
            onRemove = { onEvent(CreateProfileUiEvent.RemovePhoto) },
            onRetry = { onEvent(CreateProfileUiEvent.RetryPhoto) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}