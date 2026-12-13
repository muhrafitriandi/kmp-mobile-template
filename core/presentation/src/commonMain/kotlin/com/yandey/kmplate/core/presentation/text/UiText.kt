package com.yandey.kmplate.core.presentation.text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** A message that travels through state or effects. Resolved in the UI, never in the ViewModel, so a language change applies. */
@Immutable
public sealed interface UiText {
    /** A string resource with its format arguments (`%1$s`, `%2$d`), in order. */
    public data class Resource(
        val res: StringResource,
        val args: List<Any> = emptyList(),
    ) : UiText {
        public constructor(res: StringResource, vararg args: Any) : this(res, args.toList())
    }

    /**
     * A `<plurals>` resource: [quantity] picks the form for the language, [args] fill its placeholders. The count is not an
     * argument by itself: pass it in [args] too when the text shows it ("%1$d articles").
     */
    public data class Plural(
        val res: PluralStringResource,
        val quantity: Int,
        val args: List<Any> = emptyList(),
    ) : UiText {
        public constructor(res: PluralStringResource, quantity: Int, vararg args: Any) : this(res, quantity, args.toList())
    }

    /** Text written for users by the backend (validation messages). Never an exception message. */
    public data class Dynamic(val value: String) : UiText
}

@Composable
public fun UiText.asString(): String = when (this) {
    is UiText.Resource -> stringResource(res, *args.toTypedArray())
    is UiText.Plural -> pluralStringResource(res, quantity, *args.toTypedArray())
    is UiText.Dynamic -> value
}

/** For use outside composition, e.g. right before `showSnackbar`. */
public suspend fun UiText.asStringAsync(): String = when (this) {
    is UiText.Resource -> getString(res, *args.toTypedArray())
    is UiText.Plural -> getPluralString(res, quantity, *args.toTypedArray())
    is UiText.Dynamic -> value
}