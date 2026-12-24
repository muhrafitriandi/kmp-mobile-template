package com.yandey.kmplate.privacy

import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yandey.kmplate.core.testing.ui.enablePlatformAccessibilityChecks
import io.kotest.matchers.shouldBe
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ProtectScreenUiTest {
    @Test
    fun screenshotsAreRefused_onlyWhileTheScreenIsSensitive() = runComposeUiTest {
        enablePlatformAccessibilityChecks()
        var sensitive by mutableStateOf(true)
        var activity: ComponentActivity? = null
        setContent {
            activity = LocalActivity.current as? ComponentActivity
            ProtectScreen(enabled = sensitive)
        }

        fun isSecure() = runOnIdle { checkNotNull(activity).window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0 }

        isSecure() shouldBe true
        sensitive = false
        isSecure() shouldBe false
    }
}