package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Icon
import androidx.compose.material3.LeadingIconTab
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabIndicatorScope
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.Spacing

/** Primary tabs sit under the top bar (icon above the label); Secondary tabs sit inside content (icon beside it). */
public enum class TabBarType { Primary, Secondary }

/**
 * One tab of a TabBar; [icon] shows with `showIcons`.
 *
 * @property label The tab's name.
 * @property icon The tab's icon, shown when the bar shows icons, or null.
 */
@Immutable
public data class TabItem(
    val label: String,
    val icon: Painter? = null,
)

/**
 * Color overrides for [TabBar]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property containerColor The container color.
 * @property indicatorColor The indicator color.
 * @property selectedContentColor The selected content color.
 * @property unselectedContentColor The unselected content color.
 */
@Immutable
public data class TabBarColors(
    val containerColor: Color = Color.Unspecified,
    val indicatorColor: Color = Color.Unspecified,
    val selectedContentColor: Color = Color.Unspecified,
    val unselectedContentColor: Color = Color.Unspecified,
)

/** Default values for [TabBar]. */
public object TabBarDefaults {
    /** [TabBarColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    public fun colors(
        containerColor: Color = Color.Unspecified,
        indicatorColor: Color = Color.Unspecified,
        selectedContentColor: Color = Color.Unspecified,
        unselectedContentColor: Color = Color.Unspecified,
    ): TabBarColors = TabBarColors(containerColor, indicatorColor, selectedContentColor, unselectedContentColor)
}

/**
 * Switches between related views at the same level (M3 Primary/Secondary(Scrollable)TabRow + Tab). [selectedIndex] is
 * the current tab; [onTabSelected] gets the tapped index. [scrollable] lets more tabs than fit scroll sideways.
 */
@Composable
public fun TabBar(
    tabs: List<TabItem>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    type: TabBarType = TabBarType.Primary,
    scrollable: Boolean = false,
    showIcons: Boolean = false,
    colors: TabBarColors = TabBarDefaults.colors(),
    textStyle: TextStyle? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val primary = type == TabBarType.Primary
    val container = colors.containerColor.takeOrElse { scheme.surface }
    val selectedContent = colors.selectedContentColor.takeOrElse { if (primary) scheme.primary else scheme.onSurface }
    val unselectedContent = colors.unselectedContentColor.takeOrElse { scheme.onSurfaceVariant }
    val indicatorColor = colors.indicatorColor.takeOrElse { scheme.primary }
    val indicator: @Composable TabIndicatorScope.() -> Unit = {
        if (primary) {
            TabRowDefaults.PrimaryIndicator(Modifier.tabIndicatorOffset(selectedIndex, matchContentSize = true), width = Dp.Unspecified, color = indicatorColor)
        } else {
            TabRowDefaults.SecondaryIndicator(Modifier.tabIndicatorOffset(selectedIndex, matchContentSize = false), color = indicatorColor)
        }
    }
    val tabContent: @Composable () -> Unit = {
        tabs.forEachIndexed { index, tab ->
            val label: @Composable () -> Unit = { Text(tab.label, style = textStyle ?: MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            val icon = tab.icon?.takeIf { showIcons }
            val selected = index == selectedIndex
            val onClick = { onTabSelected(index) }
            val iconContent: (@Composable () -> Unit)? = icon?.let { { Icon(it, contentDescription = null) } }
            if (iconContent != null && !primary) {
                LeadingIconTab(selected, onClick, label, iconContent, selectedContentColor = selectedContent, unselectedContentColor = unselectedContent)
            } else {
                Tab(selected, onClick, text = label, icon = iconContent, selectedContentColor = selectedContent, unselectedContentColor = unselectedContent)
            }
        }
    }
    val index = selectedIndex
    when {
        primary && scrollable -> PrimaryScrollableTabRow(index, modifier, containerColor = container, contentColor = selectedContent, indicator = indicator, tabs = tabContent)
        primary -> PrimaryTabRow(index, modifier, containerColor = container, contentColor = selectedContent, indicator = indicator, tabs = tabContent)
        scrollable -> SecondaryScrollableTabRow(index, modifier, containerColor = container, contentColor = selectedContent, indicator = indicator, tabs = tabContent)
        else -> SecondaryTabRow(index, modifier, containerColor = container, contentColor = selectedContent, indicator = indicator, tabs = tabContent)
    }
}

private val SampleTabs
    @Composable get() = listOf(
        TabItem("Flights", AppIcons.Send),
        TabItem("Trips", AppIcons.Bookmark),
        TabItem("Explore", AppIcons.Search),
        TabItem("Photos", AppIcons.Image),
        TabItem("Saved", AppIcons.Star),
        TabItem("Settings", AppIcons.Settings),
    )

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun TabBarTypesPreview() {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
        TabBarType.entries.forEach { type ->
            TabBar(tabs = SampleTabs.take(3), selectedIndex = 0, onTabSelected = {}, type = type)
            TabBar(tabs = SampleTabs.take(3), selectedIndex = 1, onTabSelected = {}, type = type, showIcons = true)
        }
    }
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
private fun TabBarScrollablePreview() {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
        TabBar(tabs = SampleTabs, selectedIndex = 4, onTabSelected = {}, scrollable = true)
        TabBar(tabs = SampleTabs, selectedIndex = 2, onTabSelected = {}, type = TabBarType.Secondary, scrollable = true)
    }
}