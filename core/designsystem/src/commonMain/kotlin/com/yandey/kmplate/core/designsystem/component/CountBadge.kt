package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.Spacing

/**
 * Color overrides for [CountBadge]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property containerColor The container color.
 * @property contentColor The content color.
 */
@Immutable
data class CountBadgeColors(
    val containerColor: Color = Color.Unspecified,
    val contentColor: Color = Color.Unspecified,
)

/** Default values for [CountBadge]. */
object CountBadgeDefaults {
    /** [CountBadgeColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    fun colors(containerColor: Color = Color.Unspecified, contentColor: Color = Color.Unspecified): CountBadgeColors = CountBadgeColors(containerColor, contentColor)
}

/** Counts above this show as "999+". */
internal const val BADGE_MAX_COUNT = 999

private const val MAX_BADGE_TEXT_SIZE = 1.3f

/** What a badge shows for [count]: the number, or "999+" past [BADGE_MAX_COUNT]. Negative counts show 0. */
internal fun badgeText(count: Int): String = if (count > BADGE_MAX_COUNT) "$BADGE_MAX_COUNT+" else count.coerceAtLeast(0).toString()

/**
 * A dot or a number for unread or pending items (M3 Badge). Put it in the `badge` slot of a BadgedBox around the icon
 * it belongs to. [count] null shows a dot.
 */
@Composable
fun CountBadge(
    modifier: Modifier = Modifier,
    count: Int? = null,
    colors: CountBadgeColors = CountBadgeDefaults.colors(),
) {
    val scheme = MaterialTheme.colorScheme
    Badge(
        modifier = modifier,
        containerColor = colors.containerColor.takeOrElse { scheme.error },
        contentColor = colors.contentColor.takeOrElse { scheme.onError },
        // It sits on an icon that doesn't grow, so it may only grow a little, or it covers the icon.
        content = count?.let { { LimitedTextSize(MAX_BADGE_TEXT_SIZE) { Text(badgeText(it), maxLines = 1) } } },
    )
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun CountBadgeStatesPreview() {
    // A long count is wider than its icon, so the icons are as far apart as in a bar.
    Row(Modifier.padding(Spacing.L), horizontalArrangement = Arrangement.spacedBy(Spacing.Xxl + Spacing.M)) {
        listOf(null, 3, 42, 1200).forEach { count ->
            BadgedBox(badge = { CountBadge(count = count) }) { Icon(AppIcons.Notifications, contentDescription = null) }
        }
        BadgedBox(badge = { CountBadge(count = 7, colors = CountBadgeDefaults.colors(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary)) }) {
            Icon(AppIcons.Mail, contentDescription = null)
        }
    }
}