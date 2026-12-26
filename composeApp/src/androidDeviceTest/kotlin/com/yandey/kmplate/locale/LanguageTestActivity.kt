package com.yandey.kmplate.locale

import android.content.Context
import androidx.activity.ComponentActivity
import com.yandey.kmplate.core.platform.language.applyLanguageSetting

/** Takes the user's language as `MainActivity` does. */
class LanguageTestActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        applyLanguageSetting()
    }
}