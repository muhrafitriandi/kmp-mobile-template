package com.yandey.kmplate.core.designsystem.component

import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithContentDescription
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