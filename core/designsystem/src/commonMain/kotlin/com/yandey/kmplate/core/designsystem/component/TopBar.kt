package com.yandey.kmplate.core.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.yandey.kmplate.core.designsystem.generated.resources.Res
import com.yandey.kmplate.core.designsystem.generated.resources.cd_back
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.preview.AppPreviewWrapper
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.designsystem.theme.Spacing
import org.jetbrains.compose.resources.StringResource

/** Small and CenterAligned are one line; Medium and Large show a bigger title that collapses on scroll. */
enum class TopBarType { Small, CenterAligned, Medium, Large }

/**
 * Color overrides for [TopBar]. A slot left `Color.Unspecified` keeps the theme role the spec gives it.
 *
 * @property containerColor The container color.
 * @property scrolledContainerColor The scrolled container color.
 * @property titleColor The title color.
 */
@Immutable
data class TopBarColors(
    val containerColor: Color = Color.Unspecified,
    val scrolledContainerColor: Color = Color.Unspecified,
    val titleColor: Color = Color.Unspecified,
)

/** Default values for [TopBar]. */
object TopBarDefaults {
    /**
     * What screen readers say for a back arrow ("Back", in the app's language), shared by every screen:
     * `navigationContentDescription = stringResource(TopBarDefaults.backContentDescription)`. Tests find the button with
     * `getString(TopBarDefaults.backContentDescription)`.
     */
    val backContentDescription: StringResource = Res.string.cd_back

    /** [TopBarColors] with the given overrides; slots left `Color.Unspecified` keep the theme roles. */
    fun colors(
        containerColor: Color = Color.Unspecified,
        scrolledContainerColor: Color = Color.Unspecified,
        titleColor: Color = Color.Unspecified,
    ): TopBarColors = TopBarColors(containerColor, scrolledContainerColor, titleColor)
}

/**
 * The bar at the top of a screen (M3 TopAppBar / CenterAlignedTopAppBar / MediumFlexibleTopAppBar /
 * LargeFlexibleTopAppBar). [navigationIcon] becomes an icon button that calls [onNavigationClick] and is announced as
 * [navigationContentDescription]. [actions] holds the trailing icon buttons.
 *
 * Pass a [scrollBehavior] (`TopAppBarDefaults.exitUntilCollapsedScrollBehavior()` and its nestedScroll on the content)
 * to collapse Medium/Large titles while the content scrolls. [scrolled] = true pins the scrolled container color
 * instead, for a screen that tracks its scroll state itself.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    type: TopBarType = TopBarType.Small,
    navigationIcon: Painter? = null,
    onNavigationClick: (() -> Unit)? = null,
    navigationContentDescription: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
    scrolled: Boolean = false,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    colors: TopBarColors = TopBarDefaults.colors(),
    titleStyle: TextStyle? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val scrolledContainer = colors.scrolledContainerColor.takeOrElse { scheme.surfaceContainer }
    val container = colors.containerColor.takeOrElse { scheme.surface }
    val singleLine = type == TopBarType.Small || type == TopBarType.CenterAligned
    // M3 fades the container of a one-line bar to any new color, so another theme would reach the bar after the rest of the
    // screen (KMP-6302). Such a bar draws its own container instead, and fades between the two colors only when scrolling.
    val barModifier = if (singleLine) {
        val scrolledFraction by animateFloatAsState(if (scrolled || scrollBehavior.isOverContent()) 1f else 0f, MaterialTheme.motionScheme.defaultEffectsSpec())
        modifier.drawBehind { drawRect(lerp(container, scrolledContainer, scrolledFraction)) }
    } else {
        modifier
    }
    val barColors = TopAppBarDefaults.topAppBarColors(
        containerColor = if (singleLine) {
            Color.Transparent
        } else if (scrolled) {
            scrolledContainer
        } else {
            container
        },
        scrolledContainerColor = if (singleLine) Color.Transparent else scrolledContainer,
        titleContentColor = colors.titleColor.takeOrElse { scheme.onSurface },
    )
    val titleContent: @Composable () -> Unit = {
        // A heading, so screen readers can jump to the screen's title.
        Text(
            text = title,
            modifier = Modifier.semantics { heading() },
            style = titleStyle ?: type.titleStyle(MaterialTheme.typography),
            maxLines = if (singleLine) 1 else 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
    val subtitleContent: (@Composable () -> Unit)? = subtitle?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } }
    val navigationContent: @Composable () -> Unit = { navigationIcon?.let { NavigationIcon(it, onNavigationClick, navigationContentDescription) } }
    M3TopAppBar(type, barModifier, titleContent, subtitleContent, navigationContent, actions, barColors, scrollBehavior)
}

/** Whether content has scrolled under the bar, with the threshold M3 uses. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TopAppBarScrollBehavior?.isOverContent(): Boolean {
    val over by remember(this) { derivedStateOf { this != null && state.overlappedFraction > OVER_CONTENT_FRACTION } }
    return over
}

private const val OVER_CONTENT_FRACTION = 0.01f

@Composable
private fun NavigationIcon(
    icon: Painter,
    onClick: (() -> Unit)?,
    contentDescription: String?,
) {
    if (onClick != null) {
        IconButton(onClick = onClick) { Icon(icon, contentDescription = contentDescription) }
    } else {
        Icon(icon, contentDescription = contentDescription)
    }
}

/** The M3 bar for [type]; a Small/CenterAligned bar with a subtitle uses the TopAppBar overload that has one. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun M3TopAppBar(
    type: TopBarType,
    modifier: Modifier,
    titleContent: @Composable () -> Unit,
    subtitleContent: (@Composable () -> Unit)?,
    navigationContent: @Composable () -> Unit,
    actions: @Composable RowScope.() -> Unit,
    barColors: TopAppBarColors,
    scrollBehavior: TopAppBarScrollBehavior?,
) {
    when (type) {
        TopBarType.Small, TopBarType.CenterAligned -> {
            val alignment = if (type == TopBarType.CenterAligned) Alignment.CenterHorizontally else Alignment.Start
            when {
                subtitleContent != null -> TopAppBar(
                    title = titleContent,
                    subtitle = subtitleContent,
                    modifier = modifier,
                    navigationIcon = navigationContent,
                    actions = actions,
                    titleHorizontalAlignment = alignment,
                    colors = barColors,
                    scrollBehavior = scrollBehavior,
                )

                type == TopBarType.CenterAligned -> CenterAlignedTopAppBar(
                    title = titleContent,
                    modifier = modifier,
                    navigationIcon = navigationContent,
                    actions = actions,
                    colors = barColors,
                    scrollBehavior = scrollBehavior,
                )

                else -> TopAppBar(
                    title = titleContent,
                    modifier = modifier,
                    navigationIcon = navigationContent,
                    actions = actions,
                    colors = barColors,
                    scrollBehavior = scrollBehavior,
                )
            }
        }

        TopBarType.Medium -> MediumFlexibleTopAppBar(
            title = titleContent,
            modifier = modifier,
            subtitle = subtitleContent,
            navigationIcon = navigationContent,
            actions = actions,
            colors = barColors,
            scrollBehavior = scrollBehavior,
        )

        TopBarType.Large -> LargeFlexibleTopAppBar(
            title = titleContent,
            modifier = modifier,
            subtitle = subtitleContent,
            navigationIcon = navigationContent,
            actions = actions,
            colors = barColors,
            scrollBehavior = scrollBehavior,
        )
    }
}

/** `spec.tokens.titleStyles`: the title's type role per bar type. */
internal fun TopBarType.titleStyle(typography: Typography): TextStyle = when (this) {
    TopBarType.Small, TopBarType.CenterAligned -> typography.titleLarge
    TopBarType.Medium -> typography.headlineMedium
    TopBarType.Large -> typography.displaySmall
}

@Composable
private fun SampleActions() {
    IconButton(onClick = {}) { Icon(AppIcons.Search, contentDescription = "Search") }
    IconButton(onClick = {}) { Icon(AppIcons.MoreVert, contentDescription = "More") }
}

@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun TopBarTypesPreview() {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        TopBarType.entries.forEach { type ->
            TopBar(
                title = "Trips",
                type = type,
                navigationIcon = AppIcons.ArrowBack,
                onNavigationClick = {},
                navigationContentDescription = "Back",
                actions = { SampleActions() },
            )
        }
    }
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun TopBarSubtitleAndScrolledPreview() {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        TopBar(title = "Lisbon", subtitle = "14 – 21 June", navigationIcon = AppIcons.ArrowBack, onNavigationClick = {}, navigationContentDescription = "Back")
        TopBar(title = "Scrolled", scrolled = true, actions = { SampleActions() })
        TopBar(title = "A very long screen title that has to be cut off at the end", type = TopBarType.CenterAligned)
    }
}