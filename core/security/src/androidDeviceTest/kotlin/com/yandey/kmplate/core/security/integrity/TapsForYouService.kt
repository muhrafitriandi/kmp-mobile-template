package com.yandey.kmplate.core.security.integrity

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

/** Declared in the test manifest with `canPerformGestures`, so [ScreenControlAppsCheck] has an app to find. Never turned on. */
class TapsForYouService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit
}