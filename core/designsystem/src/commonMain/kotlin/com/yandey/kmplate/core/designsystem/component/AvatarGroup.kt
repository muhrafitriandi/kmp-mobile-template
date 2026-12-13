package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.takeOrElse
import com.yandey.kmplate.core.designsystem.generated.resources.Res
import com.yandey.kmplate.core.designsystem.generated.resources.common_more_count
import com.yandey.kmplate.core.designsystem.generated.resources.common_people_count
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/**
 * One person in an AvatarGroup: their initials, and their photo when there is one.
 *
 * @property initials Shown when there is no [image]: one or two letters.
 * @property image The person's photo, or null.
 */
@Immutable
public data class AvatarData(
    val initials: String,
    val image: Painter? = null,
)

/**
 * Color overrides for [AvatarGroup]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property overflowContainerColor The color of the "+n" avatar for the people not shown.
 */
@Immutable
public data class AvatarGroupColors(val overflowContainerColor: Color = Color.Unspecified)

/** Default values for [AvatarGroup]. */
public object AvatarGroupDefaults {
    /** [AvatarGroupColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    public fun colors(overflowContainerColor: Color = Color.Unspecified): AvatarGroupColors = AvatarGroupColors(overflowContainerColor)
}

private val DefaultOverlap = 8.dp
private val DefaultRingWidth = 2.dp
private const val OVERFLOW_TEXT_FRACTION = 0.34f

/**
 * A stack of overlapping avatars for the people in a trip, chat or project. The first [maxVisible] show; the rest
 * collapse into a "+N" avatar. Each avatar gets a ring ([ringWidth], [ringColor]) so the overlap stays readable.
 * Screen readers hear one "N people" label.
 */
@Composable
public fun AvatarGroup(
    avatars: List<AvatarData>,
    modifier: Modifier = Modifier,
    maxVisible: Int = 4,
    size: ComponentSize = ComponentSize.Medium,
    overlap: Dp = Dp.Unspecified,
    ringWidth: Dp = Dp.Unspecified,
    ringColor: Color = Color.Unspecified,
    colors: AvatarGroupColors = AvatarGroupDefaults.colors(),
) {
    val scheme = MaterialTheme.colorScheme
    val visible = avatars.take(maxVisible.coerceAtLeast(1))
    val overflow = avatars.size - visible.size
    val ring = BorderStroke(ringWidth.takeOrElse { DefaultRingWidth }, ringColor.takeOrElse { scheme.surface })
    val tones = listOf(
        AvatarDefaults.colors(scheme.primaryContainer, scheme.onPrimaryContainer),
        AvatarDefaults.colors(scheme.secondaryContainer, scheme.onSecondaryContainer),
        AvatarDefaults.colors(scheme.tertiaryContainer, scheme.onTertiaryContainer),
    )
    val label = stringResource(Res.string.common_people_count, avatars.size)
    Row(
        modifier.clearAndSetSemantics { contentDescription = label },
        horizontalArrangement = Arrangement.spacedBy(-overlap.takeOrElse { DefaultOverlap }),
    ) {
        visible.forEachIndexed { index, person ->
            Avatar(
                initials = person.initials,
                content = if (person.image != null) AvatarContent.Image else AvatarContent.Initials,
                image = person.image,
                size = size,
                colors = tones[index % tones.size],
                border = ring,
            )
        }
        if (overflow > 0) {
            val side = size.avatarSize
            Surface(
                Modifier.size(side),
                shape = CircleShape,
                color = colors.overflowContainerColor.takeOrElse { scheme.surfaceContainerHighest },
                contentColor = scheme.onSurfaceVariant,
                border = ring,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(stringResource(Res.string.common_more_count, overflow), fontSize = (side * OVERFLOW_TEXT_FRACTION).fixedSp(), fontWeight = FontWeight.Medium, maxLines = 1)
                }
            }
        }
    }
}

private val SamplePeople = listOf("AL", "GH", "KJ", "MT", "RB", "SC", "DW", "EN").map { AvatarData(it) }

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun AvatarGroupPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.M)) {
        AvatarGroup(avatars = SamplePeople.take(3))
        AvatarGroup(avatars = SamplePeople)
        AvatarGroup(avatars = SamplePeople, maxVisible = 6, size = ComponentSize.Small, overlap = 12.dp)
    }
}