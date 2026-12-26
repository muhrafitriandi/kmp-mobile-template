package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.yandey.kmplate.core.designsystem.icon.AppIcons
import com.yandey.kmplate.core.designsystem.theme.AppTheme
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.matchers.shouldBe
import kotlin.test.Test

/** Navigation behavior on a device and the iOS simulator (`*UiTest` never runs on the host JVM). Labels are test data, not app strings. */
@OptIn(ExperimentalTestApi::class)
class NavigationUiTest {
    @Test
    fun topBar_navigationIcon_callsBack_underItsDescription() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var clicks = 0
        setContent {
            AppTheme(dynamicColor = false) {
                TopBar(title = "Trips", navigationIcon = AppIcons.ArrowBack, onNavigationClick = { clicks++ }, navigationContentDescription = "Back")
            }
        }

        onNodeWithContentDescription("Back").performClick()

        clicks shouldBe 1
    }

    /** The bar draws its own container (KMP-6302), so it also has to follow the scroll state itself. */
    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun topBar_takesTheScrolledColor_onlyWhileContentIsUnderIt() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        // The limit rememberTopAppBarState starts with; with 0 the state never looks at the content offset.
        val scroll = TopAppBarState(initialHeightOffsetLimit = -Float.MAX_VALUE, initialHeightOffset = 0f, initialContentOffset = 0f)
        var atTop = Color.Unspecified
        var scrolled = Color.Unspecified
        setContent {
            AppTheme(dynamicColor = false) {
                atTop = MaterialTheme.colorScheme.surface
                scrolled = MaterialTheme.colorScheme.surfaceContainer
                TopBar(title = "Trips", modifier = Modifier.testTag("bar"), scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(scroll))
            }
        }
        val corner = { onNodeWithTag("bar").captureToImage().toPixelMap()[0, 0] }
        corner() shouldBe atTop

        scroll.contentOffset = -1_000f
        waitForIdle()
        corner() shouldBe scrolled

        scroll.contentOffset = 0f
        waitForIdle()
        corner() shouldBe atTop
    }

    @Test
    fun bottomNavBar_selectsTheTappedItem_andShowsItsBadge() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent {
            var selected by remember { mutableIntStateOf(0) }
            AppTheme(dynamicColor = false) {
                BottomNavBar(
                    items = listOf(NavItem("Home", AppIcons.Home), NavItem("Search", AppIcons.Search), NavItem("Inbox", AppIcons.Mail, badgeCount = 3)),
                    selectedIndex = selected,
                    onItemSelected = { selected = it },
                )
            }
        }

        onNodeWithText("Search").assertIsNotSelected().performClick()
        waitForIdle()

        onNodeWithText("Search").assertIsSelected()
        onNodeWithText("Home").assertIsNotSelected()
        onNodeWithText("3", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun bottomNavBar_withoutLabels_namesItemsForScreenReaders() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var selected = -1
        setContent {
            AppTheme(dynamicColor = false) {
                BottomNavBar(
                    items = listOf(NavItem("Home", AppIcons.Home), NavItem("Search", AppIcons.Search), NavItem("Inbox", AppIcons.Mail)),
                    selectedIndex = 0,
                    onItemSelected = { selected = it },
                    labels = NavLabelVisibility.Never,
                )
            }
        }

        onNodeWithContentDescription("Inbox").performClick()

        selected shouldBe 2
    }

    @Test
    fun tabBar_reportsTheTappedTab() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var selected = 0
        setContent {
            AppTheme(dynamicColor = false) {
                TabBar(tabs = listOf(TabItem("Flights"), TabItem("Trips"), TabItem("Explore")), selectedIndex = 0, onTabSelected = { selected = it })
            }
        }

        onNodeWithText("Flights").assertIsSelected()
        onNodeWithText("Explore").performClick()

        selected shouldBe 2
    }

    @Test
    fun tabBar_whoseLabelsDontFit_scrollsToTheSelectedTab() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        setContent {
            AppTheme(dynamicColor = false) {
                val tabs = listOf("Recommended", "Neighborhoods", "Transportation", "Accommodation").map { TabItem(it) }
                TabBar(tabs, selectedIndex = 3, onTabSelected = {}, Modifier.requiredWidth(320.dp))
            }
        }
        waitForIdle()

        onNodeWithText("Accommodation").assertIsDisplayed()
        onNodeWithText("Recommended").assertIsNotDisplayed().performScrollTo().assertIsDisplayed()
    }
}