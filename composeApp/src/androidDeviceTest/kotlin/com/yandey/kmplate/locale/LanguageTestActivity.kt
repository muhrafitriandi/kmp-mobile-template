package com.yandey.kmplate.locale

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Text
import androidx.compose.runtime.SideEffect
import com.yandey.kmplate.composeapp.generated.resources.Res
import com.yandey.kmplate.composeapp.generated.resources.integrity_developer_title
import com.yandey.kmplate.core.platform.language.applyLanguageSetting
import org.jetbrains.compose.resources.stringResource

/** Takes the user's language as `MainActivity` does, and stays open when it changes. */
class LanguageTestActivity : ComponentActivity() {
    /** The text on screen. */
    var text = ""
        private set

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        applyLanguageSetting()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            InLanguage(selected = null) {
                val title = stringResource(Res.string.integrity_developer_title)
                Text(title)
                SideEffect { text = title }
            }
        }
    }
}