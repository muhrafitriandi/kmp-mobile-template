package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.Spacing

/** Primary tabs sit under the top bar (icon above the label); Secondary tabs sit inside content (icon beside it). */
enum class TabBarType { Primary, Secondary }

/**
 * One tab of a TabBar; [icon] shows with `showIcons`.
 *
 * @property label The tab's name.
 * @property icon The tab's icon, shown when the bar shows icons, or null.
 */
@Immutable
data class TabItem(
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
data class TabBarColors(
    val containerColor: Color = Color.Unspecified,
    val indicatorColor: Color = Color.Unspecified,
    val selectedContentColor: Color = Color.Unspecified,
    val unselectedContentColor: Color = Color.Unspecified,
)

/** Default values for [TabBar]. */
object TabBarDefaults {
    /** [TabBarColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    fun colors(
        containerColor: Color = Color.Unspecified,
        indicatorColor: Color = Color.Unspecified,
        selectedContentColor: Color = Color.Unspecified,
        unselectedContentColor: Color = Color.Unspecified,
    ): TabBarColors = TabBarColors(containerColor, indicatorColor, selectedContentColor, unselectedContentColor)
}

/**
 * Switches between related views at the same level (M3 Primary/Secondary(Scrollable)TabRow + Tab). [selectedIndex] is
 * the current tab; [onTabSelected] gets the tapped index. [scrollable] lets more tabs than fit scroll sideways. Tabs whose
 * labels don't fit (large text, a narrow window) always scroll, so that every label stays readable.
 */
@Composable
fun TabBar(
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
    val labelStyle = textStyle ?: MaterialTheme.typography.titleSmall
    val tabContent: @Composable () -> Unit = {
        tabs.forEachIndexed { index, tab ->
            val label: @Composable () -> Unit = { Text(tab.label, style = labelStyle, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            val icon = tab.icon?.takeIf { showIcons }
            val selected = index == selectedIndex
            val onClick = { onTabSelected(index) }
            val iconContent: (@Composable () -> Unit)? = icon?.let { { Icon(it, contentDescription = null) } }
            // Other colors, as in another theme starts the tab again: M3 would fade its colors after the rest of the screen (KMP-6302).
            key(selectedContent, unselectedContent) {
                if (iconContent != null && !primary) {
                    LeadingIconTab(selected, onClick, label, iconContent, selectedContentColor = selectedContent, unselectedContentColor = unselectedContent)
                } else {
                    Tab(selected, onClick, text = label, icon = iconContent, selectedContentColor = selectedContent, unselectedContentColor = unselectedContent)
                }
            }
        }
    }
    val index = selectedIndex
    val widestTab = widestTab(tabs, labelStyle, iconBesideLabel = showIcons && !primary)
    BoxWithConstraints(modifier, propagateMinConstraints = true) {
        val scrolls = scrollable || widestTab * tabs.size > maxWidth
        when {
            primary && scrolls -> PrimaryScrollableTabRow(index, containerColor = container, contentColor = selectedContent, indicator = indicator, tabs = tabContent)
            primary -> PrimaryTabRow(index, containerColor = container, contentColor = selectedContent, indicator = indicator, tabs = tabContent)
            scrolls -> SecondaryScrollableTabRow(index, containerColor = container, contentColor = selectedContent, indicator = indicator, tabs = tabContent)
            else -> SecondaryTabRow(index, containerColor = container, contentColor = selectedContent, indicator = indicator, tabs = tabContent)
        }
    }
}

/** The width the tab with the longest label needs to show all of it. Tabs that don't scroll are all equally wide. */
@Composable
private fun widestTab(
    tabs: List<TabItem>,
    labelStyle: TextStyle,
    iconBesideLabel: Boolean,
): Dp {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(tabs, labelStyle, iconBesideLabel, measurer, density) {
        val widest = tabs.maxOfOrNull { tab ->
            val label = with(density) { measurer.measure(tab.label, labelStyle, maxLines = 1).size.width.toDp() }
            if (iconBesideLabel && tab.icon != null) label + IconBesideLabelWidth else label
        }
        (widest ?: 0.dp) + TabPadding * 2
    }
}

/** The padding M3's Tab puts on both sides of its label. */
private val TabPadding = 16.dp

/** The icon of M3's LeadingIconTab and the space after it. */
private val IconBesideLabelWidth = 32.dp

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
internal fun TabBarTypesPreview() {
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
internal fun TabBarScrollablePreview() {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
        TabBar(tabs = SampleTabs, selectedIndex = 4, onTabSelected = {}, scrollable = true)
        TabBar(tabs = SampleTabs, selectedIndex = 2, onTabSelected = {}, type = TabBarType.Secondary, scrollable = true)
    }
}