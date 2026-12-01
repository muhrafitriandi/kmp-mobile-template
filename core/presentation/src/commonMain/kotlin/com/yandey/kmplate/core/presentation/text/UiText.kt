package com.yandey.kmplate.core.presentation.text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/** A message that travels through state or effects. Resolved in the UI, never in the ViewModel, so a language change applies. */
@Immutable
sealed interface UiText {
    data class Resource(
        val res: StringResource,
        val args: List<Any> = emptyList(),
    ) : UiText {
        constructor(res: StringResource, vararg args: Any) : this(res, args.toList())
    }

    /** Text written for users by the backend (validation messages). Never an exception message. */
    data class Dynamic(val value: String) : UiText
}

@Composable
fun UiText.asString(): String = when (this) {
    is UiText.Resource -> stringResource(res, *args.toTypedArray())
    is UiText.Dynamic -> value
}

/** For use outside composition, e.g. right before `showSnackbar`. */
suspend fun UiText.asStringAsync(): String = when (this) {
    is UiText.Resource -> getString(res, *args.toTypedArray())
    is UiText.Dynamic -> value
}