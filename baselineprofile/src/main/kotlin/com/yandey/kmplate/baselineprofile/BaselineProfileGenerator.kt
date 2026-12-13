package com.yandey.kmplate.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Generates `:androidApp`'s baseline profile: `./gradlew :androidApp:generateBaselineProfile` with a device or emulator
 * (API 28+) connected. The result lands in `androidApp/src/release/generated/baselineProfiles/` and is committed.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun startupJourney() = rule.collect(packageName = targetPackage, includeInStartupProfile = true) {
        pressHome()
        startActivityAndWait()
        // Then what the start screen does most: add your app's main journey here.
        scrollArticleList() // sample:articles
    }
}