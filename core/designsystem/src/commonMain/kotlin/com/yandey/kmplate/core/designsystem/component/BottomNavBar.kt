package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.dp
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.Spacing

/** When item labels show: on every item, only on the selected one, or never (icons only). */
enum class NavLabelVisibility { Always, Selected, Never }

/**
 * One destination of a BottomNavBar. [selectedIcon] (often the filled variant) replaces [icon] while selected.
 * [badgeCount]: null = no badge, 0 = a dot, n = the count (999+ above 999).
 *
 * @property label The destination's name, always shown under the icon.
 * @property icon The icon.
 * @property selectedIcon The icon while selected, or null to keep [icon].
 * @property badgeCount The badge number, or null for no badge.
 */
@Immutable
data class NavItem(
    val label: String,
    val icon: Painter,
    val selectedIcon: Painter? = null,
    val badgeCount: Int? = null,
)

/**
 * Color overrides for [BottomNavBar]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property containerColor The container color.
 * @property indicatorColor The indicator color.
 * @property selectedContentColor The selected content color.
 * @property unselectedContentColor The unselected content color.
 */
@Immutable
data class BottomNavBarColors(
    val containerColor: Color = Color.Unspecified,
    val indicatorColor: Color = Color.Unspecified,
    val selectedContentColor: Color = Color.Unspecified,
    val unselectedContentColor: Color = Color.Unspecified,
)

/** Default values for [BottomNavBar]. */
object BottomNavBarDefaults {
    /** [BottomNavBarColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    fun colors(
        containerColor: Color = Color.Unspecified,
        indicatorColor: Color = Color.Unspecified,
        selectedContentColor: Color = Color.Unspecified,
        unselectedContentColor: Color = Color.Unspecified,
    ): BottomNavBarColors = BottomNavBarColors(containerColor, indicatorColor, selectedContentColor, unselectedContentColor)
}

/**
 * Switches between the app's 3 to 5 top-level destinations (M3 NavigationBar + NavigationBarItem). [selectedIndex] is
 * the current destination; [onItemSelected] gets the tapped index.
 */
@Composable
fun BottomNavBar(
    items: List<NavItem>,
    selectedIndex: Int,
    onItemSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    labels: NavLabelVisibility = NavLabelVisibility.Always,
    colors: BottomNavBarColors = BottomNavBarDefaults.colors(),
) {
    val scheme = MaterialTheme.colorScheme
    val itemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = colors.selectedContentColor,
        selectedTextColor = colors.selectedContentColor,
        indicatorColor = colors.indicatorColor,
        unselectedIconColor = colors.unselectedContentColor,
        unselectedTextColor = colors.unselectedContentColor,
    )
    BoxWithConstraints(modifier, propagateMinConstraints = true) {
        val room = (maxWidth - ItemSpacing * (items.size - 1)) / items.size.coerceAtLeast(1) - LabelMargin
        LimitedTextSize(textSizeThatFits(items.map { it.label }, MaterialTheme.typography.labelMedium) { widths -> widths.all { it <= room } }) {
            NavigationBar(containerColor = colors.containerColor.takeOrElse { scheme.surfaceContainer }) {
                items.forEachIndexed { index, item ->
                    val selected = index == selectedIndex
                    // Other colors, as in another theme starts the item again: M3 would fade its colors after the rest of the screen (KMP-6302).
                    key(itemColors) {
                        NavigationBarItem(
                            selected = selected,
                            onClick = { onItemSelected(index) },
                            icon = {
                                val painter = if (selected) item.selectedIcon ?: item.icon else item.icon
                                // Without a visible label the icon carries the name.
                                val description = if (labels == NavLabelVisibility.Never) item.label else null
                                val badgeCount = item.badgeCount
                                if (badgeCount == null) {
                                    Icon(painter, contentDescription = description)
                                } else {
                                    BadgedBox(badge = { CountBadge(count = badgeCount.takeIf { it > 0 }) }) { Icon(painter, contentDescription = description) }
                                }
                            },
                            label = if (labels == NavLabelVisibility.Never) null else ({ Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis) }),
                            alwaysShowLabel = labels == NavLabelVisibility.Always,
                            colors = itemColors,
                        )
                    }
                }
            }
        }
    }
}

/** The space M3's NavigationBar leaves between two items. */
private val ItemSpacing = 8.dp

/** The least space between two labels, on top of [ItemSpacing]. */
private val LabelMargin = 8.dp

private val SampleItems
    @Composable get() = listOf(
        NavItem("Home", AppIcons.Home, AppIcons.HomeFilled),
        NavItem("Search", AppIcons.Search, AppIcons.SearchFilled),
        NavItem("Saved", AppIcons.Bookmark, AppIcons.BookmarkFilled),
        NavItem("Inbox", AppIcons.Mail, AppIcons.MailFilled, badgeCount = 3),
        NavItem("Profile", AppIcons.Person, AppIcons.PersonFilled, badgeCount = 0),
    )

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun BottomNavBarLabelsPreview() {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        NavLabelVisibility.entries.forEach { BottomNavBar(items = SampleItems, selectedIndex = 0, onItemSelected = {}, labels = it) }
    }
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun BottomNavBarThreeItemsPreview() {
    BottomNavBar(items = SampleItems.take(3), selectedIndex = 2, onItemSelected = {})
}