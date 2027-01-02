package com.yandey.kmplate.core.designsystem.component

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.designsystem.icon.AppIconsPreview
import com.yandey.kmplate.core.testing.ui.checkInEveryUserSetting
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import kotlin.test.Test
import kotlin.time.Duration.Companion.minutes

/**
 * Every component's previews with large text, in the dark theme, right to left and in a narrow window. A new preview goes in
 * here (Konsist: `ScreenStateTest`). On a device and the iOS simulator (`*UiTest` never runs on the host JVM).
 */
@OptIn(ExperimentalTestApi::class)
class UserSettingsUiTest {
    @Test
    fun componentsAToL_workWithEverySetting() = runComposeUiTest(testTimeout = TIMEOUT) {
        enablePlatformAccessibilityChecks()
        checkInEveryUserSetting(scrolls = true) {
            sample("App icons") { AppIconsPreview() }
            sample("Avatar sizes") { AvatarSizesPreview() }
            sample("Avatar content and shapes") { AvatarContentAndShapesPreview() }
            sample("Avatar group") { AvatarGroupPreview() }
            sample("Bottom nav bar labels") { BottomNavBarLabelsPreview() }
            sample("Bottom nav bar three items") { BottomNavBarThreeItemsPreview() }
            sample("Bottom sheet content") { BottomSheetContentPreview() }
            sample("Box button styles") { BoxButtonStylesPreview() }
            sample("Box button sizes") { BoxButtonSizesPreview() }
            sample("Box button toggle") { BoxButtonTogglePreview() }
            sample("Calendar strip states") { CalendarStripStatesPreview() }
            sample("Chat bubble group") { ChatBubbleGroupPreview() }
            sample("Chat bubble replies") { ChatBubbleRepliesPreview() }
            sample("Chat bubble statuses") { ChatBubbleStatusesPreview() }
            sample("Chip states") { ChipStatesPreview() }
            sample("Circle icon button styles") { CircleIconButtonStylesPreview() }
            sample("Circle icon button toggle") { CircleIconButtonTogglePreview() }
            sample("Code input states") { CodeInputStatesPreview() }
            sample("Color swatch picker states") { ColorSwatchPickerStatesPreview() }
            sample("Confirm dialog") { ConfirmDialogPreview() }
            sample("Confirm dialog destructive") { ConfirmDialogDestructivePreview() }
            sample("Confirm dialog single action") { ConfirmDialogSingleActionPreview() }
            sample("Content card styles") { ContentCardStylesPreview() }
            sample("Content card full") { ContentCardFullPreview() }
            sample("Content card disabled") { ContentCardDisabledPreview() }
            sample("Corner badge styles") { CornerBadgeStylesPreview() }
            sample("Corner badge corners") { CornerBadgeCornersPreview() }
            sample("Count badge states") { CountBadgeStatesPreview() }
            sample("Countdown styles") { CountdownStylesPreview() }
            sample("Countdown units and urgent") { CountdownUnitsAndUrgentPreview() }
            sample("Coupon ticket tones") { CouponTicketTonesPreview() }
            sample("Coupon ticket layouts") { CouponTicketLayoutsPreview() }
            sample("Currency field states") { CurrencyFieldStatesPreview() }
            sample("Empty state vertical") { EmptyStateVerticalPreview() }
            sample("Empty state compact") { EmptyStateCompactPreview() }
            sample("Empty state title only") { EmptyStateTitleOnlyPreview() }
            sample("Expandable section styles") { ExpandableSectionStylesPreview() }
            sample("Expandable section collapsed") { ExpandableSectionCollapsedPreview() }
            sample("File attachment card states") { FileAttachmentCardStatesPreview() }
            sample("File attachment chip states") { FileAttachmentChipStatesPreview() }
            sample("Floating button sizes") { FloatingButtonSizesPreview() }
            sample("Floating button colors") { FloatingButtonColorsPreview() }
            sample("Floating button extended") { FloatingButtonExtendedPreview() }
            sample("Inline banner tones") { InlineBannerTonesPreview() }
            sample("Inline banner styles") { InlineBannerStylesPreview() }
            sample("Input field states") { InputFieldStatesPreview() }
            sample("Labeled checkbox states") { LabeledCheckboxStatesPreview() }
            sample("Labeled radio button states") { LabeledRadioButtonStatesPreview() }
            sample("Labeled switch states") { LabeledSwitchStatesPreview() }
            sample("List row lines") { ListRowLinesPreview() }
            sample("List row interactive") { ListRowInteractivePreview() }
            sample("List row placeholder") { ListRowPlaceholderPreview() }
            sample("Loading overlay blocking") { LoadingOverlayBlockingPreview() }
            sample("Loading overlay inline") { LoadingOverlayInlinePreview() }
        }
    }

    @Test
    fun componentsMToZ_workWithEverySetting() = runComposeUiTest(testTimeout = TIMEOUT) {
        enablePlatformAccessibilityChecks()
        checkInEveryUserSetting(scrolls = true) {
            sample("Message bar states") { MessageBarStatesPreview() }
            sample("Message sheet") { MessageSheetPreview() }
            sample("Message sheet destructive") { MessageSheetDestructivePreview() }
            sample("Morph loader states") { MorphLoaderStatesPreview() }
            sample("Password field states") { PasswordFieldStatesPreview() }
            sample("Password strength meter states") { PasswordStrengthMeterStatesPreview() }
            sample("Phone field states") { PhoneFieldStatesPreview() }
            sample("Pill button styles") { PillButtonStylesPreview() }
            sample("Pill button sizes") { PillButtonSizesPreview() }
            sample("Pill button toggle") { PillButtonTogglePreview() }
            sample("Popup menu states") { PopupMenuStatesPreview() }
            sample("Popup menu text only") { PopupMenuTextOnlyPreview() }
            sample("Progress bar states") { ProgressBarStatesPreview() }
            sample("Progress ring states") { ProgressRingStatesPreview() }
            sample("Pull to refresh refreshing") { PullToRefreshRefreshingPreview() }
            sample("Pull to refresh idle") { PullToRefreshIdlePreview() }
            sample("Quantity stepper styles") { QuantityStepperStylesPreview() }
            sample("Quantity stepper states") { QuantityStepperStatesPreview() }
            sample("Range value slider states") { RangeValueSliderStatesPreview() }
            sample("Rating bar states") { RatingBarStatesPreview() }
            sample("Receipt summary full") { ReceiptSummaryFullPreview() }
            sample("Receipt summary compact leaders") { ReceiptSummaryCompactLeadersPreview() }
            sample("Search field states") { SearchFieldStatesPreview() }
            sample("Section header states") { SectionHeaderStatesPreview() }
            sample("Segmented control single") { SegmentedControlSinglePreview() }
            sample("Segmented control multi") { SegmentedControlMultiPreview() }
            sample("Segmented control disabled") { SegmentedControlDisabledPreview() }
            sample("Separator horizontal") { SeparatorHorizontalPreview() }
            sample("Separator vertical") { SeparatorVerticalPreview() }
            sample("Shimmer shapes") { ShimmerShapesPreview() }
            sample("Shimmer static") { ShimmerStaticPreview() }
            sample("Square icon button styles") { SquareIconButtonStylesPreview() }
            sample("Square icon button toggle") { SquareIconButtonTogglePreview() }
            sample("Stat card styles") { StatCardStylesPreview() }
            sample("Stat card formats") { StatCardFormatsPreview() }
            sample("Status tag tones") { StatusTagTonesPreview() }
            sample("Status tag leading and sizes") { StatusTagLeadingAndSizesPreview() }
            sample("Step indicator styles") { StepIndicatorStylesPreview() }
            sample("Step indicator vertical") { StepIndicatorVerticalPreview() }
            sample("Swipe reveal row states") { SwipeRevealRowStatesPreview() }
            sample("Tab bar types") { TabBarTypesPreview() }
            sample("Tab bar scrollable") { TabBarScrollablePreview() }
            sample("Timeline markers") { TimelineMarkersPreview() }
            sample("Timeline time start dashed") { TimelineTimeStartDashedPreview() }
            sample("Top bar types") { TopBarTypesPreview() }
            sample("Top bar subtitle and scrolled") { TopBarSubtitleAndScrolledPreview() }
            sample("Usage bar legends") { UsageBarLegendsPreview() }
            sample("Value slider states") { ValueSliderStatesPreview() }
        }
    }

    private companion object {
        /** About 200 screens, each with its accessibility checks. */
        val TIMEOUT = 5.minutes
    }
}