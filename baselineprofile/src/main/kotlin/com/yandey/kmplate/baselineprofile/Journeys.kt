package com.yandey.kmplate.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until

// sample:start articles
/** How long the article list may take to show up: the first start reads the network. */
private const val LIST_TIMEOUT_MS = 15_000L
private const val FLINGS = 3

/** Keeps the fling away from the system gesture areas at the screen edges. */
private const val GESTURE_MARGIN_FRACTION = 5
// sample:end

/** The app under test. Its id depends on the environment (`.dev`, `.qa`), so the `baselineprofile` convention plugin passes it in. */
internal val targetPackage: String
    get() = InstrumentationRegistry.getArguments().getString("targetAppId")
        ?.takeIf { it.isNotEmpty() }
        ?: error("No targetAppId instrumentation argument: run through :androidApp:generateBaselineProfile or :baselineprofile:connected*AndroidTest")

// sample:start articles

/** The article list (start route), once it shows. */
internal fun MacrobenchmarkScope.articleList(): UiObject2 = device.wait(Until.findObject(By.scrollable(true)), LIST_TIMEOUT_MS)
    ?.apply { setGestureMargin(device.displayWidth / GESTURE_MARGIN_FRACTION) }
    ?: error("No scrollable article list after $LIST_TIMEOUT_MS ms. Is the device online?")

/** The reference journey: the article list appears, then gets scrolled. */
internal fun MacrobenchmarkScope.flingArticleList(direction: Direction = Direction.DOWN) {
    val list = articleList()
    repeat(FLINGS) {
        list.fling(direction)
        device.waitForIdle()
    }
}
// sample:end