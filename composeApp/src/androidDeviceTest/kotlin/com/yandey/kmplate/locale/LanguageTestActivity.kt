package com.yandey.kmplate.locale

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.SideEffect
import com.yandey.kmplate.appearance.SystemBarsFollowTheme
import com.yandey.kmplate.composeapp.generated.resources.Res
import com.yandey.kmplate.composeapp.generated.resources.integrity_developer_title
import com.yandey.kmplate.core.designsystem.theme.ThemeMode
import org.jetbrains.compose.resources.stringResource

/** Stays open when the language changes, as `MainActivity` does, in the theme the phone is not in. */
class LanguageTestActivity : ComponentActivity() {
    /** The text on screen. */
    var text = ""
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            SystemBarsFollowTheme(if (isSystemInDarkTheme()) ThemeMode.LIGHT else ThemeMode.DARK)
            InLanguage(selected = null) {
                val title = stringResource(Res.string.integrity_developer_title)
                Text(title)
                SideEffect { text = title }
            }
        }
    }
}