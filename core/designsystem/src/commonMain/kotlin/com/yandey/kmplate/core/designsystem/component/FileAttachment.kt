package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.yandey.kmplate.core.designsystem.generated.resources.Res
import com.yandey.kmplate.core.designsystem.generated.resources.cd_remove
import com.yandey.kmplate.core.designsystem.generated.resources.cd_retry_upload
import com.yandey.kmplate.core.designsystem.generated.resources.common_file_details
import com.yandey.kmplate.core.designsystem.generated.resources.common_upload_failed
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.ShapeTokens
import com.yandey.kmplate.core.designsystem.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/** Where an attached file's upload is: in progress, finished, or failed. */
enum class UploadState { Uploading, Done, Failed }

/** Chip = one compact line (name only), Card = name, size or status, and a progress bar while uploading. */
enum class AttachmentStyle { Chip, Card }

/**
 * Color overrides for [FileAttachment]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property containerColor The container color.
 * @property iconColor The icon color.
 */
@Immutable
data class FileAttachmentColors(
    val containerColor: Color = Color.Unspecified,
    val iconColor: Color = Color.Unspecified,
)

/** Default values for [FileAttachment]. */
object FileAttachmentDefaults {
    /** [FileAttachmentColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    fun colors(containerColor: Color = Color.Unspecified, iconColor: Color = Color.Unspecified): FileAttachmentColors = FileAttachmentColors(containerColor, iconColor)
}

/** `spec.tokens.types` of FileAttachment: the icon and tint picked by the file's extension. */
internal enum class FileKind(val extensions: Set<String>) {
    Pdf(setOf("pdf")),
    Image(setOf("jpg", "jpeg", "png")),
    Document(setOf("docx")),
    Archive(setOf("zip")),
    Other(emptySet()),
}

internal fun fileKind(fileName: String): FileKind {
    val extension = fileName.substringAfterLast('.', "").lowercase()
    return FileKind.entries.firstOrNull { extension in it.extensions } ?: FileKind.Other
}

internal fun FileKind.tint(scheme: ColorScheme): Color = when (this) {
    FileKind.Pdf -> scheme.error
    FileKind.Image -> scheme.tertiary
    FileKind.Document -> scheme.primary
    FileKind.Archive -> scheme.secondary
    FileKind.Other -> scheme.onSurfaceVariant
}

private val FileKind.icon: Painter
    @Composable get() = when (this) {
        FileKind.Pdf, FileKind.Document -> AppIcons.Description
        FileKind.Image -> AppIcons.Image
        FileKind.Archive -> AppIcons.Inventory2
        FileKind.Other -> AppIcons.AttachFile
    }

private val SizeUnits = listOf("B", "KB", "MB", "GB")
private const val BYTES_PER_UNIT = 1024.0
private const val ONE_DECIMAL_BELOW = 10.0
private const val TENTHS = 10

/** "512 B", "1.2 MB", "34 MB": binary units like the spec's playground, one decimal below 10. Negative reads as 0. */
internal fun formatFileSize(bytes: Long): String {
    var value = bytes.coerceAtLeast(0).toDouble()
    var unit = 0
    while (value >= BYTES_PER_UNIT && unit < SizeUnits.lastIndex) {
        value /= BYTES_PER_UNIT
        unit++
    }
    val number = when {
        unit == 0 -> bytes.coerceAtLeast(0).toString()
        value < ONE_DECIMAL_BELOW -> (value * TENTHS).roundToLong().let { "${it / TENTHS}.${it % TENTHS}" }
        else -> value.roundToLong().toString()
    }
    return "$number ${SizeUnits[unit]}"
}

private const val ICON_TILE_ALPHA = 0.14f
private const val PERCENT = 100
private val ChipPadding = 6.dp
private val ActionIcon = 20.dp
private val UploadBarSpacing = 6.dp
private val ChipTile = 28.dp
private val CardTile = 40.dp
private val ChipIcon = 18.dp
private val ChipProgress = 20.dp
private val ChipProgressStroke = 3.dp

/**
 * A file being sent or already attached: its type icon, [fileName] (shortened in the middle), size and upload [state].
 * While uploading, [progress] (0..1) shows; a failed upload offers [onRetry]; [showRemove] offers [onRemove].
 */
@Composable
fun FileAttachment(
    fileName: String,
    sizeBytes: Long,
    modifier: Modifier = Modifier,
    state: UploadState = UploadState.Done,
    progress: Float = 0f,
    style: AttachmentStyle = AttachmentStyle.Card,
    showRemove: Boolean = true,
    onRemove: () -> Unit = {},
    onRetry: () -> Unit = {},
    colors: FileAttachmentColors = FileAttachmentDefaults.colors(),
    shape: Shape? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val chip = style == AttachmentStyle.Chip
    val kind = fileKind(fileName)
    val tint = colors.iconColor.takeOrElse { kind.tint(scheme) }
    val failed = state == UploadState.Failed
    val uploading = state == UploadState.Uploading
    Surface(
        modifier = modifier,
        shape = shape ?: if (chip) ShapeTokens.LargeIncreased else ShapeTokens.Medium,
        color = colors.containerColor.takeOrElse { if (chip) scheme.surfaceContainerHigh else scheme.surfaceContainerLow },
        border = BorderStroke(DefaultBorderWidth, if (failed) scheme.error else scheme.outlineVariant),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FileTile(kind.icon, tint, chip)
            // The touch target of an action already leaves space beside the text.
            val hasAction = failed || showRemove || (uploading && chip)
            Column(Modifier.weight(1f, fill = !chip).padding(end = if (hasAction) 0.dp else Spacing.M)) {
                Text(
                    fileName,
                    modifier = Modifier.padding(top = if (chip) 0.dp else Spacing.M),
                    color = scheme.onSurface,
                    style = if (chip) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.MiddleEllipsis,
                )
                if (!chip) FileStatus(statusText(fileName, sizeBytes, state, progress), failed, progress.takeIf { uploading })
            }
            TrailingAction(state, chip, progress, showRemove, onRetry, onRemove)
        }
    }
}

/** The icon of the file's kind on a tinted tile, with the space around it. */
@Composable
private fun FileTile(
    icon: Painter,
    tint: Color,
    chip: Boolean,
) {
    val padding = if (chip) PaddingValues(start = ChipPadding, top = ChipPadding, end = Spacing.S, bottom = ChipPadding) else PaddingValues(Spacing.M)
    Box(
        Modifier.padding(padding)
            .size(if (chip) ChipTile else CardTile)
            .background(tint.copy(alpha = ICON_TILE_ALPHA), if (chip) CircleShape else ShapeTokens.Small),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, modifier = if (chip) Modifier.size(ChipIcon) else Modifier, tint = tint)
    }
}

/** The second line of a card, with a bar below it while [progress] is known. */
@Composable
private fun FileStatus(
    text: String,
    failed: Boolean,
    progress: Float?,
) {
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.padding(bottom = Spacing.M)) {
        Text(text, color = if (failed) scheme.error else scheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        progress?.let { UploadBar(it) }
    }
}

@Composable
private fun UploadBar(progress: Float) = LinearProgressIndicator(
    progress = { progress.coerceIn(0f, 1f) },
    modifier = Modifier.padding(top = UploadBarSpacing).fillMaxWidth(),
    gapSize = 0.dp,
    drawStopIndicator = {},
)

/** A small progress ring on an uploading chip, retry on a failed upload, else remove when [showRemove]. */
@Composable
private fun TrailingAction(
    state: UploadState,
    chip: Boolean,
    progress: Float,
    showRemove: Boolean,
    onRetry: () -> Unit,
    onRemove: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    when {
        state == UploadState.Uploading && chip -> ProgressRing(Modifier.padding(Spacing.S).size(ChipProgress), progress = progress, thickness = ChipProgressStroke)

        state == UploadState.Failed -> IconButton(onClick = onRetry) {
            Icon(AppIcons.Refresh, contentDescription = stringResource(Res.string.cd_retry_upload), modifier = Modifier.size(ActionIcon), tint = scheme.error)
        }

        showRemove -> IconButton(onClick = onRemove) {
            Icon(AppIcons.Close, contentDescription = stringResource(Res.string.cd_remove), modifier = Modifier.size(ActionIcon), tint = scheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun statusText(
    fileName: String,
    sizeBytes: Long,
    state: UploadState,
    progress: Float,
): String = when (state) {
    UploadState.Uploading -> stringResource(Res.string.common_file_details, "${(progress.coerceIn(0f, 1f) * PERCENT).roundToInt()}%", formatFileSize(sizeBytes))
    UploadState.Failed -> stringResource(Res.string.common_upload_failed)
    UploadState.Done -> stringResource(Res.string.common_file_details, formatFileSize(sizeBytes), fileName.substringAfterLast('.', "").uppercase())
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun FileAttachmentCardStatesPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        FileAttachment(fileName = "Itinerary-Lisbon-June-2026-final.pdf", sizeBytes = 1_240_000)
        FileAttachment(fileName = "beach.jpg", sizeBytes = 3_800_000, state = UploadState.Uploading, progress = 0.42f)
        FileAttachment(fileName = "visa-documents.zip", sizeBytes = 18_400_000, state = UploadState.Failed)
        FileAttachment(fileName = "notes.txt", sizeBytes = 512, showRemove = false)
    }
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun FileAttachmentChipStatesPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        UploadState.entries.forEach { FileAttachment(fileName = "booking.docx", sizeBytes = 84_000, state = it, progress = 0.6f, style = AttachmentStyle.Chip) }
    }
}