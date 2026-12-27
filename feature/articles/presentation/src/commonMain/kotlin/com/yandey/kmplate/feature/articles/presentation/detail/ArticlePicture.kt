package com.yandey.kmplate.feature.articles.presentation.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.designsystem.component.BoxButton
import com.yandey.kmplate.core.designsystem.component.ButtonStyle
import com.yandey.kmplate.core.designsystem.component.FileAttachment
import com.yandey.kmplate.core.designsystem.component.ProgressBar
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.theme.Spacing
import com.yandey.kmplate.feature.articles.presentation.generated.resources.Res
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_picture_cancel
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_picture_download
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_picture_open
import com.yandey.kmplate.feature.articles.presentation.generated.resources.articles_picture_share
import org.jetbrains.compose.resources.stringResource

/** The article's picture as a file: the button to download it, how far it is, then what to do with it. */
@Composable
internal fun ArticlePicture(
    picture: PictureDownload,
    onEvent: (ArticleDetailUiEvent.Picture) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (picture) {
        PictureDownload.None -> BoxButton(
            text = stringResource(Res.string.articles_picture_download),
            onClick = { onEvent(ArticleDetailUiEvent.DownloadPicture) },
            modifier = modifier,
            style = ButtonStyle.Outlined,
            leadingIcon = AppIcons.Download,
        )

        is PictureDownload.Running -> Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            ProgressBar(Modifier.fillMaxWidth(), determinate = picture.progress != null, progress = picture.progress ?: 0f)
            BoxButton(
                text = stringResource(Res.string.articles_picture_cancel),
                onClick = { onEvent(ArticleDetailUiEvent.CancelDownload) },
                style = ButtonStyle.Outlined,
                leadingIcon = AppIcons.Close,
            )
        }

        is PictureDownload.Done -> DownloadedPicture(picture.file, onEvent, modifier)
    }
}

@Composable
private fun DownloadedPicture(
    file: LocalFile,
    onEvent: (ArticleDetailUiEvent.Picture) -> Unit,
    modifier: Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        FileAttachment(file.name, file.sizeBytes, Modifier.fillMaxWidth(), showRemove = false)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            BoxButton(text = stringResource(Res.string.articles_picture_open), onClick = { onEvent(ArticleDetailUiEvent.OpenPicture) }, leadingIcon = AppIcons.Image)
            BoxButton(
                text = stringResource(Res.string.articles_picture_share),
                onClick = { onEvent(ArticleDetailUiEvent.SharePicture) },
                style = ButtonStyle.Outlined,
                leadingIcon = AppIcons.Share,
            )
        }
    }
}