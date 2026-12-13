package com.yandey.kmplate.core.testing.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Typography
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import com.yandey.kmplate.core.designsystem.theme.ExtendedColors

/**
 * The spec names a color role (`"primary"`, `"success"`); this is that role's color. Color getters on ColorScheme are
 * mangled (`getPrimary-0d7_KjU`) because Color is an inline class. Roles M3 doesn't have (success, warning, info) come
 * from [extended].
 */
fun ColorScheme.role(name: String, extended: ExtendedColors? = null): Color {
    val getter = "get" + name.replaceFirstChar(Char::uppercase)
    fun Any.colorOrNull() = javaClass.methods.firstOrNull { it.name == getter || it.name.startsWith("$getter-") }?.let { Color((it.invoke(this) as Long).toULong()) }
    return colorOrNull() ?: extended?.colorOrNull() ?: error("No color role $name")
}

/** The spec names a type role (`"labelLarge"`); this is that role's style. */
fun Typography.role(name: String): TextStyle = Typography::class.java.getMethod("get" + name.replaceFirstChar(Char::uppercase)).invoke(this) as TextStyle