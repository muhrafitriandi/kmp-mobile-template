package com.yandey.kmplate.core.designsystem.preview

import androidx.compose.ui.tooling.preview.Preview

/**
 * Renders the preview right to left (Arabic locale; the strings fall back to English), so a screen or a directional
 * component shows that it mirrors. Put it on the screens' content preview and on every component that draws or
 * gestures by direction (kmp-compose-components, "Right to left").
 */
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.ANNOTATION_CLASS, AnnotationTarget.FUNCTION)
@Preview(name = "RTL", locale = "ar")
public annotation class PreviewRtl