package com.yandey.kmplate.locale

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Text
import androidx.compose.runtime.SideEffect
import com.yandey.kmplate.composeapp.generated.resources.Res
import com.yandey.kmplate.composeapp.generated.resources.integrity_developer_title
import org.jetbrains.compose.resources.stringResource

/** Stays open when the language changes, as `MainActivity` does. */
class LanguageTestActivity : ComponentActivity() {
    /** The text on screen. */
    var text = ""
        private set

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