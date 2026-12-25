package com.yandey.kmplate.core.presentation.text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import com.yandey.kmplate.core.designsystem.format.LocaleFormat
import com.yandey.kmplate.core.designsystem.format.currentLocaleTag
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** A message that travels through state or effects. Resolved in the UI, never in the ViewModel, so a language change applies. */
@Immutable
sealed interface UiText {
    /**
     * A string resource with its format arguments (`%1$s`, `%2$d`), in order. A `LocalDate` and a [LocalizedNumber] are written
     * in the user's locale when the text is shown; any other argument as it is.
     *
     * @property res The string resource.
     * @property args Its format arguments, in order.
     */
    data class Resource(
        val res: StringResource,
        val args: List<Any> = emptyList(),
    ) : UiText {
        constructor(res: StringResource, vararg args: Any) : this(res, args.toList())
    }

    /**
     * A `<plurals>` resource: [quantity] picks the form for the language, [args] fill its placeholders. The count is not an
     * argument by itself: pass it in [args] too when the text shows it ("%1$d articles").
     *
     * @property res The plurals resource.
     * @property quantity The count that picks the plural form.
     * @property args Its format arguments, in order.
     */
    data class Plural(
        val res: PluralStringResource,
        val quantity: Int,
        val args: List<Any> = emptyList(),
    ) : UiText {
        constructor(res: PluralStringResource, quantity: Int, vararg args: Any) : this(res, quantity, args.toList())
    }

    /**
     * Text written for users by the backend (validation messages). Never an exception message.
     *
     * @property value The text, shown as is.
     */
    data class Dynamic(val value: String) : UiText
}

/**
 * A number that a [UiText] writes with the locale's grouping and decimals ("1,500.5"). A plain `Int` argument stays as it is, which
 * suits a year or an id.
 *
 * @property value The number.
 */
data class LocalizedNumber(val value: Number)

/** Resolves the text in the current language. Recomposes when the language changes. */
@Composable
fun UiText.asString(): String = when (this) {
    is UiText.Resource -> stringResource(res, *args.localized())
    is UiText.Plural -> pluralStringResource(res, quantity, *args.localized())
    is UiText.Dynamic -> value
}

/** For use outside composition, e.g. right before `showSnackbar`. */
suspend fun UiText.asStringAsync(): String = when (this) {
    is UiText.Resource -> getString(res, *args.localized())
    is UiText.Plural -> getPluralString(res, quantity, *args.localized())
    is UiText.Dynamic -> value
}

/** The arguments as the string shows them. */
internal fun List<Any>.localized(localeTag: String = currentLocaleTag()): Array<Any> = map { argument ->
    when (argument) {
        is LocalDate -> LocaleFormat.date(argument, localeTag = localeTag)
        is LocalizedNumber -> LocaleFormat.number(argument.value, localeTag)
        else -> argument
    }
}.toTypedArray()