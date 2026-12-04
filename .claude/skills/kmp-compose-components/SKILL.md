---
name: kmp-compose-components
description: |
  Building individual Compose Multiplatform UI components for this Kotlin Multiplatform (Android + iOS) template - parameter design (state in, named lambdas out), no local state, reusing core:designsystem first, Material 3 as the base for design-system components, the design system spec in docs/design-system as the API contract and the component naming rule (PillButton, BoxButton; no App prefix), the AppIcons object (no Material Icons artifact), IconButton wrapping and contentDescription, sizing with relative modifiers, theme colors and extended colors, AppTheme with theme mode and dynamic color, tokens (Spacing, Elevation, ShapeTokens, StateOpacity), slot composables, decomposition and visibility, modifier extensions (plain chains or Modifier.Node, never composed), Compose resources and the string naming rule, the LoadingOverlay, previews for every distinct state, animations in graphicsLayer, effect handlers and accessibility. Use this skill whenever writing or modifying a composable function that is NOT an Entry/Screen-level composable: buttons, cards, list items, toolbars, input fields, bottom sheets, dialogs, any extracted sub-composable, or a core:designsystem component. This skill applies every time you write raw Compose UI code for a component — even small ones. For Entry/Screen composables, use kmp-presentation-mvi and kmp-compose-architecture instead. Trigger on phrases like "create a component", "composable function", "IconButton", "Icon composable", "AppIcons", "Icons.Default", "preview", "PreviewParameter", "modifier extension", "composed", "Modifier.Node", "slot API", "design system component", "design system spec", "spec.js", "shared button", "custom icon button", "design-system icon button", "wrap Material 3", "FilledTonalIconButton", "TabRow", "top app bar component", "text field component", "tab layout component", "segmented control", "dropdown menu component", "confirmation dialog component", "contentDescription", "fillMaxWidth", "MaterialTheme.colorScheme", "Spacing", "tokens", "extract composable", "reusable composable", "string resource in composable", "R.string", "string naming", "AppTheme", "dark mode", "dynamic color", "loading overlay", "Root composable", "onAction", "component", or "Compose UI".
---

# KMP Compose Component Patterns

Components are written with **Compose Multiplatform** in `commonMain` and are shared by Android and iOS: shared ones in `core:designsystem`, feature-only ones in `feature:<name>:presentation`. Code in `commonMain` must not reference Android-only APIs (`LocalContext`, `R`, `androidx.activity.*`, `android.*`). When a component truly needs a platform API, put a small `internal expect fun` in `commonMain` and the `actual`s in `androidMain` / `iosMain`, like `dynamicColorScheme()` ([AppTheme, theme mode and dynamic color](#apptheme-theme-mode-and-dynamic-color)).

> For `<Screen>Entry` / `<Screen>Screen` composables, see **kmp-presentation-mvi** (structure) and **kmp-compose-architecture** (screen anatomy, recomposition, state ownership, side effects); for structurally different layouts per window size, **compose-adaptive-layouts**; for form fields and validation, **kmp-form-validation**; for testing behaviour, **kmp-ui-testing**; for the approved libraries, **kmp-mobile-app-template** [Approved stack](../kmp-mobile-app-template/SKILL.md#7-approved-stack). The design-system spec mechanics are in [references/design-system-spec.md](references/design-system-spec.md).

Rules in this skill carry a level, so you know which ones are negotiable:

| Tag | Meaning |
|---|---|
| **[Compose]** | General Compose and Material 3 practice: true in any Compose codebase |
| **[KMP]** | What changes because the code must run on Android **and** iOS |
| **[Project]** | A mandatory rule of this template, often enforced by the build (`DesignSystemSpecParityTest` / `TokensParityTest` in `core:designsystem`, the version catalog, ktlint/Detekt), otherwise checked in review |

This skill applies to the template and to every project created from it (`docs/NEW_PROJECT.md`). How to read its examples:
- **`(live code)`** marks code in `core:designsystem`, `core:presentation` and `:composeApp`, which every project keeps.
- **`articles`** examples (`ArticleRow`, `articles_*` strings) come from the template's reference feature. A new project copies it into its first feature and then deletes it (`docs/NEW_PROJECT.md` [Replace the articles reference feature](../../../docs/NEW_PROJECT.md#3-replace-the-articles-reference-feature)).
- Every other name (`NoteItem`, `NoteFilterInput`, `TintedIconButton`, and strings such as `cd_delete`, `cd_edit_note`, `note_title_label`) is **illustrative**: those strings would live in the feature's own module.

Versions the template had when this skill was last checked: Compose Multiplatform 1.12.2, JetBrains Material 3 1.12.0-alpha03 (Expressive). Your project's `gradle/libs.versions.toml` is authoritative; never trust a version number from this text.

| API | Artifact (`commonMain`) | Added by |
| --- | --- | --- |
| `@Composable`, `remember`, `Modifier`, `Row`/`Column`/`Box`, `graphicsLayer` | `org.jetbrains.compose.runtime:runtime`, bundle `compose-ui` (`ui` + `foundation`) | `cmp.library` (runtime), `cmp.feature` / `core:designsystem` (`api`) |
| Material 3 (`IconButton`, `ElevatedCard`, `AlertDialog`, `MaterialExpressiveTheme`, …) | `org.jetbrains.compose.material3:material3` | `api` of `core:designsystem` |
| `stringResource`, `painterResource`, `Res.*` | `org.jetbrains.compose.components:components-resources` | `api` of `core:designsystem`; a feature with its own resources adds it in its build file |
| `@Preview` (`androidx.compose.ui.tooling.preview.Preview`) | `org.jetbrains.compose.ui:ui-tooling-preview`; `ui-tooling` on `androidRuntimeClasspath` only | `cmp.library` |
| `AppTheme`, tokens, `AppIcons`, `MoneyFormat`, every component | `core:designsystem` | `cmp.feature` |
| Material Icons (`Icons.Default.*`) | **not available**: no `material-icons-*` artifact in the catalog ([Icons — Project Icon Object First](#icons--project-icon-object-first)) | — |

---

## Principles

- **[Project] Reuse before you build.** Check `core:designsystem` and the spec (`docs/design-system/index.html`) first; extend a component through parameters or slots before creating a new one ([Design System Reuse](#design-system-reuse)).
- **[Project] Material 3 is the base** of every design-system component; raw `Box`/`Row`/`Column` only when no M3 component fits ([Design System Components — Material 3 First](#design-system-components--material-3-first)).
- **[Compose] State in, events out.** A component takes only the values it shows and reports what happened through named lambdas ([Parameter Design](#parameter-design), [No Local State](#no-local-state)).
- **[Project] Tokens and theme only:** `Spacing`, `Elevation`, `ShapeTokens`, `MaterialTheme.colorScheme`, `AppTheme.extendedColors`, `AppIcons`, `Res.string.*`. No raw colors, sizes or strings.
- **[Project] Previews for every distinct state**, all in `AppTheme(dynamicColor = false)` ([Previews — Every Distinct State, Always](#previews--every-distinct-state-always)).

---

## Parameter Design

Composables receive only the parameters they actually need, never the entire screen state data class. This keeps components reusable and testable, and limits recomposition to what changed.

```kotlin
// Illustrative — Good: only what it needs, descriptive lambdas
@Composable
fun NoteItem(
    title: String,
    formattedDate: String,
    onNoteClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
)

// Bad — takes the whole screen state and the screen's event dispatcher
@Composable
fun NoteItem(
    state: NoteListUiState,
    onEvent: (NoteListUiEvent) -> Unit,
    modifier: Modifier = Modifier,
)
```

- **[Compose]** Lambdas describe what happened (`onNoteClick`, `onQueryChange`), not what the caller should do. The Screen turns them into `UiEvent`s (live: `ArticleRow(article) { onEvent(ArticleListUiEvent.ArticleClicked(article.id)) }`).
- **[Compose]** Every component has `modifier: Modifier = Modifier`, the first optional parameter, applied once to the root.
- **[Project]** Design-system components follow the full M3-style API shape: required content and callbacks, `modifier`, optional content/state/look, then token-defaulted overrides (`colors = <Name>Defaults.colors()`, `shape`, …) ([Design System Spec — the API contract](#design-system-spec--the-api-contract)).

---

## No Local State

Never hold local state in composables unless it is purely Compose-internal: focus, scroll position, animation state, things with no meaning outside the composable. Domain or screen state always comes in as a parameter, and user interactions always bubble up via lambdas.

```kotlin
// Illustrative — Bad: holding screen state locally
@Composable
fun NoteItem(note: NoteUiModel) {
    var isExpanded by remember { mutableStateOf(false) } // belongs in the ViewModel's UiState
    // ...
}

// Good — state comes in, action goes out
@Composable
fun NoteItem(
    note: NoteUiModel,
    isExpanded: Boolean,
    onExpandToggle: () -> Unit,
    modifier: Modifier = Modifier,
)

// Acceptable — purely Compose-internal state
@Composable
fun NoteFilterInput(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }
    // isFocused only drives visual styling, not business logic
}
```

- **[Project]** For a real search box, use the design system's `SearchField`: the caller owns the query, the component owns only focus and visuals.
- **[Project]** Text fields keep their own cursor/selection (live `rememberTextFieldValue` in `InputFieldCore.kt`) and take the text from the caller; see **kmp-compose-architecture** [Text input](../kmp-compose-architecture/SKILL.md#text-input) for why the caller must update the value immediately.

---

## Design System Reuse

**[Project]** `:core:designsystem` is the single source of truth for shared UI primitives: buttons, cards, text fields, bars, dialogs, loaders (all 59 are in the spec, `docs/design-system/index.html`). Before building a component, check it. If one exists, use it; if it's close, extend it through parameters or slots (spec and Kotlin together) rather than creating a near-duplicate in a feature.

- **[Project]** A component used by two features moves to `core:designsystem` (and into the spec); a component used by one feature stays `internal` in that feature ([Component Decomposition & Visibility](#component-decomposition--visibility)).

---

## Design System Spec — the API contract

**[Project]** `docs/design-system/` is the approved spec of `:core:designsystem`: every component, parameter, enum entry, range and default in `docs/design-system/scripts/spec.js` exists in the Kotlin API with the same name, and nothing else does. `DesignSystemSpecParityTest` fails on any difference; `TokensParityTest` does the same for tokens, colors and typography. **Change the spec and the Kotlin component in the same commit**, then run `./gradlew check`. The mechanics (`kotlinOnly`, `previewOnly`, `kotlinName`, `IMPLEMENTED`, the full API shape, generated colors and typography, money, the change steps) are in [references/design-system-spec.md](references/design-system-spec.md).

- **[Project] Naming:** components are named after what they look like or do: `PillButton` (fully rounded), `BoxButton` (rounded rectangle), `CircleIconButton`, `InputField`, `BottomNavBar`, `MessageBar`, `LoadingOverlay`. Never a project prefix (`App…`), and never a Material 3 name (`Button`, `Card`, `Checkbox`), so a component and its M3 base can be used in the same file. `AppTheme` and `AppIcons` are the theme and the icon object, not components.
- **[Project] One file per component:** `core/designsystem/.../component/<Name>.kt` (the parity test finds `<Name>Kt`). Shared building blocks (`ButtonCore.kt`, `IconButtonCore.kt`, `InputFieldCore.kt`, `ButtonTokens.kt`) are `internal`. Adaptive layouts are the one exception: `layout/` package, not in the spec (**compose-adaptive-layouts**).
- **[Project] Shared vocabularies** are defined once: `ComponentSize`, `StatusTone`, `IconButtonStyle`. Reuse them instead of adding a per-component size or tone enum.
- **[Project] Pure logic** (scoring, masks, rounding) goes in an `internal` class or object with a unit test; prefer `clickable` targets over `pointerInput` position math, which makes Kover measure the whole file.
- **[Project] Money** is a `Long` of minor units, formatted only by `MoneyFormat`.

---

## Design System Components — Material 3 First

A *design system component* is an app-wide UI primitive in `:core:designsystem`, used by every feature: buttons, icon buttons, floating buttons, tab bars, top bars, text fields, menus, dialogs. The sections above cover using them; this one covers building them.

- **[Project]** The base **must** be a Material 3 composable. Pick the right M3 variant before customizing, then customize through its own parameters (`colors`, `shape`, `border`, `contentPadding`, slot content) before reaching for anything lower-level:
  - an icon button with a background tile starts from `FilledTonalIconButton` / `FilledIconButton` / `OutlinedIconButton`, not an `IconButton` wrapped in a `Box`;
  - a tab bar starts from `PrimaryTabRow` / `SecondaryTabRow` (or their scrollable variants) + `Tab` (live `TabBar`; plain `TabRow` is deprecated);
  - a segmented selector starts from `SingleChoiceSegmentedButtonRow` / `MultiChoiceSegmentedButtonRow` + `SegmentedButton` (live `SegmentedControl`);
  - a destructive prompt starts from `AlertDialog` (live `ConfirmDialog`), not a hand-built `Surface`.
- **[Compose]** Raw `Box` / `Column` / `Row` composition is the fallback, only when no M3 component can model the design. Starting from primitives means re-implementing 48dp touch targets, paddings, ripple and state layers, and accessibility semantics, and usually getting some of it subtly wrong.

The template's components follow this (live): `CircleIconButton` / `SquareIconButton` sit on the internal `IconButtonCore`, which is M3's `OutlinedIconButton` (or `OutlinedIconToggleButton` when `checked` is set) with the colors, border and expressive shapes of each `IconButtonStyle` (`Standard`, `Filled`, `Tonal`, `Outlined`) passed in, one base for all four so pressed and checked shape morphs behave the same; `ContentCard` is `ElevatedCard` / `Card` / `OutlinedCard` per `CardStyle`; `ConfirmDialog` is an `AlertDialog`. The example below shows only the principle:

```kotlin
// Illustrative, simplified — Good: a circular tinted icon button wraps the right M3 variant
@Composable
fun TintedIconButton(
    icon: Painter,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilledTonalIconButton(
        onClick = onClick,
        modifier = modifier,
        shape = CircleShape,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
    ) {
        Icon(painter = icon, contentDescription = contentDescription)
    }
}

// Bad — rebuilt from primitives: no real 48dp touch target, no ripple/state layer, no button role
@Composable
fun TintedIconButton(icon: Painter, contentDescription: String?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painter = icon, contentDescription = contentDescription)
    }
}
```

---

## Icons — Project Icon Object First

**[Project]** Every icon comes from `AppIcons` (`core:designsystem`, `icon/AppIcons.kt`, about 70 icons). The template has **no Material Icons artifact** (`material-icons-core` / `-extended` are in neither the version catalog nor any convention plugin), so `Icons.Default.*` doesn't compile. Adding one would be a catalog change and an ADR; add the missing vector to `AppIcons` instead.

```kotlin
// core/designsystem — icon/AppIcons.kt (live code, abridged)
object AppIcons {
    val Delete: Painter @Composable get() = painterResource(Res.drawable.ic_delete)
    val Edit: Painter @Composable get() = painterResource(Res.drawable.ic_edit)
    val Search: Painter @Composable get() = painterResource(Res.drawable.ic_search)
    val Visibility: Painter @Composable get() = painterResource(Res.drawable.ic_visibility)
    val VisibilityOff: Painter @Composable get() = painterResource(Res.drawable.ic_visibility_off)
    // …
}

// Usage (illustrative string)
Icon(painter = AppIcons.Edit, contentDescription = stringResource(Res.string.cd_edit_note))
```

- **[KMP]** Icons are Android vector drawable XML files in `core/designsystem/src/commonMain/composeResources/drawable/` (`ic_<name>.xml`). The same file works on iOS; no separate iOS asset is needed.
- **[Project]** The design system's `Res` is `internal`, so features reach icons only through `AppIcons`.
- **[Project] Adding an icon:** check `AppIcons` for an equivalent first. Otherwise take the SVG (from the app's Figma file, or Material Symbols for a standard glyph), convert it to a vector drawable (Android Studio: *New → Vector Asset*), save it as `ic_<name>.xml` in that folder, and add `val <Name>: Painter` to `AppIcons`, keeping the alphabetical order.

---

## IconButton Wrapping

**[Compose]** Every clickable icon is wrapped in an `IconButton`. A bare `Icon` with `Modifier.clickable` misses the 48dp minimum touch target and the ripple users expect. Always provide a `contentDescription` from string resources, and keep the default `IconButton` size unless the design system defines another.

When the icon's purpose can change (a toggle), the `contentDescription` reflects the current state:

```kotlin
// core/designsystem — component/PasswordField.kt (live code, the trailing icon)
IconButton(onClick = { onVisibilityChange(!visible) }, enabled = enabled) {
    Icon(
        painter = if (visible) AppIcons.VisibilityOff else AppIcons.Visibility,
        contentDescription = stringResource(if (visible) Res.string.cd_hide_password else Res.string.cd_show_password),
    )
}

// Illustrative — Bad: bare icon with clickable: no touch target, no ripple, no description
Icon(painter = AppIcons.Visibility, contentDescription = null, modifier = Modifier.clickable { onToggleVisibility() })

// Illustrative — Bad: hardcoded size on IconButton (use the 48dp default)
IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
    Icon(painter = AppIcons.Delete, contentDescription = stringResource(Res.string.cd_delete))
}
```

- **[Project]** In feature code, prefer the design system's `CircleIconButton` / `SquareIconButton` (sizes from `ComponentSize`, styles from `IconButtonStyle`) over a raw `IconButton`.

---

## Sizing

**[Compose]** Prefer relative modifiers over hardcoded dimensions. Hardcoded sizes break with font scaling and different windows, and make components rigid. Use `Modifier.height()`, `width()` or `size()` only for a true design constant.

- `fillMaxWidth()`, `fillMaxHeight()`, `fillMaxSize()`: fill available space
- `weight()` inside `Row`/`Column`: proportional distribution
- `aspectRatio()`: keep proportions
- `widthIn(min, max)`, `heightIn(min, max)`: constrained ranges
- `wrapContentWidth()`, `wrapContentHeight()`: size to content

```kotlin
// Illustrative — Good: relative sizing
Row(modifier = Modifier.fillMaxWidth()) {
    Text(text = title, modifier = Modifier.weight(1f))
    SquareIconButton(icon = AppIcons.Delete, contentDescription = stringResource(Res.string.cd_delete), onClick = onDeleteClick)
}

// Bad — hardcoded widths that break on other windows and font scales
Row(modifier = Modifier.width(360.dp)) {
    Text(text = title, modifier = Modifier.width(280.dp))
}
```

- **[Project]** A size that is a true design constant of one component (an indicator's diameter) is a named `private val` in that component's file (live: `ThumbnailSize`, `ReplyBarWidth`), not a literal at the call site. Spacing, elevation and corners are tokens ([Tokens](#tokens)).

---

## Colors from Theme

**[Project]** Colors come from `MaterialTheme.colorScheme`, or `AppTheme.extendedColors` for success / warning / info. Never reference `LightColors` / `DarkColors` or anything else in `Color.kt` directly: those are theme definitions. A hardcoded color that looks right in light theme is wrong in dark theme and with dynamic color.

```kotlin
// Good — theme-aware
Text(text = title, color = MaterialTheme.colorScheme.onSurface)
Surface(color = MaterialTheme.colorScheme.surfaceVariant) { /* … */ }

// Success, warning and info have no M3 color role: they come from the extended colors
Icon(painter = AppIcons.CheckCircle, contentDescription = null, tint = AppTheme.extendedColors.success)

// Bad — hardcoded, breaks in dark theme
Text(text = title, color = Color(0xFF1C1B1F))
```

- **[Project]** `Color.kt` (`LightColors`, `DarkColors`, the extended colors) and `Type.kt` (`AppTypography`) are **generated** from the spec's Kotlin export. Regenerate them, never edit them by hand; `TokensParityTest` fails when code and spec differ.

### AppTheme, theme mode and dynamic color

**[Project]** `AppTheme` (`core:designsystem`, `theme/AppTheme.kt`) is the only place that picks a color scheme:

```kotlin
// core/designsystem — theme/AppTheme.kt (live code)
enum class ThemeMode { SYSTEM, LIGHT, DARK }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = (if (dynamicColor) dynamicColorScheme(dark) else null) ?: if (dark) DarkColors else LightColors
    CompositionLocalProvider(LocalExtendedColors provides if (dark) DarkExtendedColors else LightExtendedColors) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            shapes = AppShapes,
            typography = AppTypography,
            content = content,
        )
    }
}

object AppTheme {
    /** Success, warning and info roles: M3 has no slots for them. */
    val extendedColors: ExtendedColors
        @Composable @ReadOnlyComposable
        get() = LocalExtendedColors.current
}

@Composable
internal expect fun dynamicColorScheme(dark: Boolean): ColorScheme?
// androidMain: API 31+ → dynamicDarkColorScheme / dynamicLightColorScheme(LocalContext.current), else null
// iosMain:     null (iOS has no wallpaper-based colors)
```

- **[Project]** The theme is **Material 3 Expressive** (`MaterialExpressiveTheme`, expressive motion), on the Material 3 version in the catalog.
- **[Project]** `:composeApp`'s `App()` wraps everything in `AppTheme { … }` with the defaults (system mode, dynamic color). When the app gets a settings store (`kmp-data-layer` [DataStore](../kmp-data-layer/SKILL.md#datastore-typed-coredatastore)), `App()` reads the user's `ThemeMode` from it and passes it in. Components never read settings themselves.
- **[KMP]** Dynamic color exists only on Android 12+; iOS always gets the generated scheme. Never assume dynamic colors in a design decision.
- **[Project]** Previews use `AppTheme(dynamicColor = false)`, so they show the spec's colors on every machine ([Previews — Every Distinct State, Always](#previews--every-distinct-state-always)).

### Tokens

**[Project]** Spacing, elevation, corners and state opacities are tokens in `core:designsystem` (`theme/Tokens.kt`, `theme/ShapeTokens.kt`), mirroring the spec's `tokens.css`. Use them instead of raw values:

| Token | Use for |
| --- | --- |
| `Spacing` (`Xxs`, `Xs`, `S`, `M`, `L`, `Xl`, `Xxl`, `Xxxl`) | padding, gaps, `Arrangement.spacedBy` |
| `Elevation` (`Level0` … `Level5`) | tonal / shadow elevation |
| `ShapeTokens` / `MaterialTheme.shapes` (`ExtraSmall` … `ExtraExtraLarge`, `Full`) | corners |
| `StateOpacity` (`HOVER`, `FOCUS`, `PRESSED`, `DRAGGED`, `DISABLED_CONTENT`, `DISABLED_CONTAINER`) | custom state layers and disabled looks |

```kotlin
Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.S)) { /* … */ }
```

The values of every token are in [references/design-system-spec.md](references/design-system-spec.md) [Tokens](references/design-system-spec.md#tokens-themetokenskt-themeshapetokenskt).

---

## Slot Composables

**[Compose]** Use `@Composable` lambda parameters for content areas whose **shape** varies; use typed parameters where only the **value** varies:

```kotlin
// core/designsystem — component/ContentCard.kt (live code, signature)
@Composable
fun ContentCard(
    modifier: Modifier = Modifier,
    style: CardStyle = CardStyle.Elevated,
    media: (@Composable () -> Unit)? = null,
    title: String? = null,
    body: String? = null,
    actions: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    colors: ContentCardColors = ContentCardDefaults.colors(),
    contentPadding: PaddingValues? = null,
    shape: Shape? = null,
    elevation: Dp = Dp.Unspecified,
    border: BorderStroke? = null,
)
```

`media` (an image, a map, a chart) and `actions` (any buttons) are slots; `title` and `body` are always a line of text, so they're typed.

- **[Compose]** Feature-level composables prefer typed parameters: slots add indirection, so use them only when the content truly varies in shape.
- **[Compose]** A main content slot goes last, so callers can pass it as a trailing lambda (live: `BottomSheet`, `PullToRefresh`).

---

## Component Decomposition & Visibility

**[Compose]** Extract a sub-composable when it is a conceptually independent piece of UI. Then keep visibility as narrow as possible:

| Visibility | When |
|---|---|
| `private` | Used only in the same file (live: `ArticleRow`, `FullScreenMessage` in `ArticleListScreen.kt`) |
| `internal` | Used across files of one feature module (live: `ArticleListScreen`, `SampleArticles`) |
| `public` | Only in `core:designsystem` (components) and `core:presentation` (shared helpers) |

When in doubt, start `private` and widen only when reuse actually happens.

---

## Modifier Extensions

**[Compose]** Write modifier extensions as plain functions that chain existing modifiers. When a modifier needs its own state or animation, implement it with `Modifier.Node` (a `ModifierNodeElement` + `Modifier.Node`). Never make a modifier extension `@Composable`, and never use `composed {}`: both tie it to composition, and `composed` allocates on every recomposition. **[Project]** The template has no `composed` anywhere.

```kotlin
// core/designsystem — component/ChatBubble.kt (live code): a plain extension over an existing modifier
private fun Modifier.replyBar(color: Color): Modifier = drawBehind {
    val width = ReplyBarWidth.toPx()
    val x = if (layoutDirection == LayoutDirection.Ltr) 0f else size.width - width
    drawRect(color, Offset(x, 0f), Size(width, size.height))
}

// Illustrative — Good: a factory over existing modifiers
fun Modifier.roundedBackground(color: Color, shape: Shape = ShapeTokens.Medium) = background(color, shape)

// Bad — composed {} (or a @Composable modifier) for something a plain chain can do
fun Modifier.roundedBackground(color: Color) = composed { background(color, RoundedCornerShape(12.dp)) }
```

- **[Compose]** Colors passed to a modifier come from the theme at the call site (`MaterialTheme.colorScheme.…`), since the extension itself isn't composable.

---

## String Resources

**[Project]** All user-facing text comes from string resources, never hardcoded strings in composables (previews excepted, [Previews — Every Distinct State, Always](#previews--every-distinct-state-always)). This enables localization and keeps text in one place.

```kotlin
// import org.jetbrains.compose.resources.stringResource
// import <module package>.generated.resources.Res
// import <module package>.generated.resources.articles_list_title
Text(text = stringResource(Res.string.articles_list_title))   // articles: live in ArticleListScreen
```

- **[KMP]** There is no `R` class in shared code: always Compose Multiplatform resources (`Res.string.*`, `Res.drawable.*`, `Res.plurals.*`). Content descriptions too: `stringResource(Res.string.cd_…)`, never a raw string.
- **[Project]** Resources are owned per module: `<module>/src/commonMain/composeResources/{values,values-<lang>,drawable}/`. Each module gets its own generated, `internal` `Res` (package `<module package>.generated.resources`) and reads only its own resources.
- **[Project]** Strings and drawables used by more than one feature live in `core:presentation` / `core:designsystem` and are exposed through public API: composables that read their own strings (`LoadingOverlay`'s "Loading"), the icon object (`AppIcons`), or `UiText` mappers (`DataError.toMessage()` uses `core:presentation`'s `error_*`). No module sets `compose.resources { publicResClass = true }`; keep `Res` internal.
- **[KMP]** Never put strings or drawables for shared UI into `androidMain/res`: iOS can't see them.
- **[Project]** Messages that carry values use positional arguments (`%1$d`) and `UiText.Resource(res, args)` (**kmp-presentation-mvi** [UiText](../kmp-presentation-mvi/SKILL.md#uitext-corepresentation)), never string concatenation.

String names follow one pattern, so a key tells you where it's used:

| Kind | Pattern | Example |
| --- | --- | --- |
| Screen text | `<feature>_<screen>_<purpose>` | `articles_list_empty_title`, `articles_detail_back` |
| Text shared by a feature's screens | `<feature>_<purpose>` | `articles_source_and_date` |
| Validation message | `<feature>_validation_<field>_<rule>` | `auth_validation_username_too_short` (illustrative) |
| Feature error | `<feature>_error_<case>` | `articles_error_subscription` (illustrative) |
| Shared (in `core:presentation` / `core:designsystem`) | `common_<purpose>`, `error_<case>` | `common_character_counter`, `error_no_internet` |
| Content description | `cd_<purpose>` | `cd_loading`, `cd_clear_search` |

---

## Loading overlay

**[Project]** `:core:designsystem` provides one component for "wait for this command to finish":

```kotlin
// core/designsystem — component/LoadingOverlay.kt (live code, signature)
enum class LoadingMode { Blocking, Inline }

@Composable
fun LoadingOverlay(
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    mode: LoadingMode = LoadingMode.Blocking,
    message: String? = null,
    colors: LoadingOverlayColors = LoadingOverlayDefaults.colors(),
    scrimOpacity: Float = DEFAULT_SCRIM_OPACITY,
)
```

- `Blocking` fills its parent with a scrim (`colorScheme.scrim`, default opacity 0.32), shows a contained `MorphLoader` (plus `message`, if given) and consumes touches. Use it while `isSubmitting` is true (**kmp-presentation-mvi** [Loading](../kmp-presentation-mvi/SKILL.md#loading)).
- `Inline` draws only the indicator, centered in its parent, for a region that is loading (a card, a list footer).
- **[Project]** It is drawn **inside** the screen's layout (a `Box` on top of the content), not as a platform `Dialog`: a dialog window can't be tested reliably with `runComposeUiTest` and steals accessibility focus.
- **[Compose]** It announces `message`, or the design system's "Loading" (`cd_loading`), via `clearAndSetSemantics { contentDescription = … }`, so the touch-swallowing layer isn't announced as a button.

---

## Previews — Every Distinct State, Always

**[Project]** Every component ships with previews that show **every distinct state it can render**, not just the happy path. A state is distinct whenever the component looks different. Enumerate them from its inputs and environment:

- **Each value of every UI-affecting `Boolean` / `enum` parameter**: `selected` true *and* false, `enabled` true *and* false, each enum entry. If two booleans both change the look, preview the meaningful combinations.
- **Each content variation**: empty, one item, many; loading, error, success; short *and* long text that wraps or truncates.
- **Width and font scale** when the layout can reflow: `@Preview(widthDp = 320)` / `@Preview(widthDp = 840)`, and `@Preview(fontScale = 2f)` when large text could break it.
- **Dark theme** when the component draws its own colors in a way that could fail there (custom containers, scrims, tints, extended colors): `AppTheme(themeMode = ThemeMode.DARK, dynamicColor = false)`.

How the template writes them (all 97 previews in `core:designsystem` follow this):

- **[Project] Grouping:** all values of **one** enum may share one preview, laid out with `entries.forEach` so variants compare side by side. Each other state (disabled, checked, long text, empty, a width or font scale) gets its own `@Preview` function. No `PreviewParameter`.
- **[Project] Theme:** every preview is wrapped in `AppTheme(dynamicColor = false)`, so it shows the spec's colors, not the wallpaper colors of the machine that renders it. Dark previews use `themeMode = ThemeMode.DARK`, which runs the same theme logic as the app (not `uiMode`, which only Android understands).
- **[Project] Names:** `private fun <Component><State>Preview()`, as an expression body: `= AppTheme(dynamicColor = false) { … }`.
- **[Project] Sample data:** realistic, short literals. Previews are the one place where hardcoded text is fine (they aren't shipped UI). Padding around the sample uses `Spacing` tokens.
- **[KMP]** Previews live in `commonMain`, next to the component, with `androidx.compose.ui.tooling.preview.Preview` (`ui-tooling-preview` from `cmp.library`; Android Studio renders them through the Android target, iOS ships nothing extra). The common annotation has `name`, `group`, `widthDp`, `heightDp`, `locale`, `fontScale`, `showBackground`, `backgroundColor`, `showSystemUi`, `uiMode`, `device`, `apiLevel` and `wallpaper`; prefer the ones that mean the same on both platforms (`widthDp`, `heightDp`, `fontScale`, `locale`) and drive the theme through `AppTheme`.

```kotlin
// core/designsystem — component/ContentCard.kt (live code)
@Preview
@Composable
private fun ContentCardStylesPreview() = AppTheme(dynamicColor = false) {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
        CardStyle.entries.forEach { ContentCard(style = it, title = "Glacier hike", body = "6.4 km loop · 3 h. Early-bird price until Friday.") }
    }
}

@Preview
@Composable
private fun ContentCardDisabledPreview() = AppTheme(dynamicColor = false) {
    ContentCard(modifier = Modifier.padding(Spacing.L), title = "Sold out", body = "Next date opens in May.", onClick = {}, enabled = false)
}
```

```kotlin
// Illustrative — the extra previews a component adds when they show something new
@Preview(name = "Long title")
@Composable
private fun NoteItemLongTitlePreview() = AppTheme(dynamicColor = false) {
    NoteItem(title = "Quarterly planning sync with the whole product and design org", formattedDate = "Mar 15, 2026", onNoteClick = {}, onDeleteClick = {})
}

@Preview(name = "Dark")
@Composable
private fun NoteItemDarkPreview() = AppTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
    NoteItem(title = "Meeting notes", formattedDate = "Mar 15, 2026", onNoteClick = {}, onDeleteClick = {})
}

// Same shape for the others: @Preview(name = "Font scale 2x", fontScale = 2f) → NoteItemLargeFontPreview,
// @Preview(name = "Expanded width", widthDp = 840) → NoteItemWidePreview
```

- Skip only states the component cannot render, and a width, font-scale or dark preview that would look exactly like an existing one. When in doubt, add it: a missing preview is the common failure, not an extra one.
- **[Project]** Previews are not tests. Behaviour (clicks, semantics, state changes) is checked with `runComposeUiTest` in `commonTest` (**kmp-ui-testing**); `core:designsystem` has one UI test file per component group (`ButtonsUiTest`, `TextInputsUiTest`, …).
- Screen previews (one per UiState) follow **kmp-presentation-mvi**; adaptive layouts preview each branch (**compose-adaptive-layouts**).

---

## Animations

**[Compose]** Read animated values inside `graphicsLayer {}`, `offset {}` or draw lambdas, so the animation runs in the layout/draw phase without recomposing every frame:

```kotlin
// Illustrative — Good: the read happens inside graphicsLayer
val scale by animateFloatAsState(if (selected) 1.1f else 1f)
Box(Modifier.graphicsLayer { scaleX = scale; scaleY = scale })

// Good — the offset lambda defers the read
val offsetY by animateDpAsState(if (expanded) 0.dp else (-16).dp)
Box(Modifier.offset { IntOffset(0, offsetY.roundToPx()) })

// Bad — Modifier.alpha(…) reads the animated value during composition: recomposes every frame
val alpha by animateFloatAsState(if (visible) 1f else 0f)
Box(Modifier.alpha(alpha))
```

Live: `ExpandableSection` rotates its arrow with `graphicsLayer { rotationZ = rotation.value }`. Deferred reads for fast-changing parameters (`() -> T`) and screen-level animation: **kmp-compose-architecture** [Animations & deferred reads](../kmp-compose-architecture/SKILL.md#animations--deferred-reads).

---

## Effect Handlers

**[Compose]** Avoid `LaunchedEffect`, `SideEffect` and `DisposableEffect` in components. If a component needs to react to a value change, that reaction almost always belongs in the caller or the ViewModel. The rare exceptions are Compose-internal concerns: requesting focus on first composition, cleaning up a callback registration. Screen-level effects: **kmp-compose-architecture** [Side effects](../kmp-compose-architecture/SKILL.md#side-effects).

---

## Accessibility

**[KMP]** `contentDescription` is read by TalkBack on Android and VoiceOver on iOS. Give every interactive or informational visual element a meaningful one from string resources; set `contentDescription = null` for purely decorative elements:

```kotlin
// Illustrative — interactive: needs a description
Icon(painter = AppIcons.Delete, contentDescription = stringResource(Res.string.cd_delete_note))

// Decorative — the text next to it already says it
Row {
    Icon(painter = AppIcons.CalendarToday, contentDescription = null)
    Text(text = formattedDate)
}
```

- **[Compose]** Interactive elements need a touch target of at least 48dp (M3 components and the design system's buttons give it by default) and a semantics role when built from primitives (`Modifier.clickable(role = Role.Button)`, `toggleable`, `selectable`).
- **[Compose]** A layer that only swallows touches or decorates (a scrim, a shimmer) clears its semantics so it isn't announced (live: `LoadingOverlay`).
- **[Project]** Behaviour and semantics are asserted in UI tests (**kmp-ui-testing**).

---

## Coming from another style

| Elsewhere | Here |
| --- | --- |
| `<Feature>Root` / `<Feature>Screen` with `onAction`, `NoteUi` | `<Screen>Entry` / `<Screen>Screen` with `onEvent`, `NoteUiModel` (**kmp-presentation-mvi**); components get named lambdas, not `onEvent` |
| `Icons.Default.*`, `Icons.AutoMirrored.*` | `AppIcons.*`; a missing icon is added as `ic_<name>.xml` ([Icons — Project Icon Object First](#icons--project-icon-object-first)) |
| "Import the vector with a Figma-to-vector skill" | Android Studio *Vector Asset* → `ic_<name>.xml` in `core:designsystem` + an `AppIcons` entry |
| `R.string.*`, `stringResource(R.string.x)`, `androidMain/res` | `Res.string.*` from the module's `commonMain/composeResources` |
| `Modifier.composed { … }`, `@Composable fun Modifier.x()` | A plain modifier chain, or `Modifier.Node` |
| `@PreviewParameter` providers | One preview per state; one enum's values in one preview via `entries.forEach` |
| Dark preview via `uiMode = UI_MODE_NIGHT_YES` | `AppTheme(themeMode = ThemeMode.DARK, dynamicColor = false)` |
| `MaterialTheme { … }` / a project theme with `App…` names in previews | `AppTheme(dynamicColor = false)` |
| `TabRow` | `PrimaryTabRow` / `SecondaryTabRow` (live `TabBar`) |
| `AppButton`, `AppCard` (project-prefixed components) | Named by look or function: `PillButton`, `BoxButton`, `ContentCard` |
| `Icon(…, Modifier.clickable { })` | `CircleIconButton` / `SquareIconButton` (or `IconButton` inside the design system) |
| Hardcoded `16.dp`, `RoundedCornerShape(12.dp)`, `Color(0xFF…)` | `Spacing.L`, `ShapeTokens.Medium`, `MaterialTheme.colorScheme.*` |

---

## Naming

| Thing | Pattern | Example |
| --- | --- | --- |
| Design-system component | Look or function, no prefix, no M3 name | `PillButton`, `BoxButton`, `MessageBar` |
| Its file | `component/<Name>.kt` | `component/BoxButton.kt` |
| Its colors / defaults | `<Name>Colors`, `<Name>Defaults.colors()` | `ContentCardColors`, `ContentCardDefaults.colors()` |
| Style / size enums | `<Thing>Style`, shared `ComponentSize`, `StatusTone` | `CardStyle`, `IconButtonStyle` |
| Previews | `private fun <Component><State>Preview()` | `ContentCardDisabledPreview` |
| Icons | `ic_<name>.xml` → `AppIcons.<Name>` | `ic_visibility_off.xml` → `AppIcons.VisibilityOff` |
| Strings | see [String Resources](#string-resources) | `articles_list_empty_title`, `cd_loading` |
| Callbacks | `on<What happened>` | `onNoteClick`, `onQueryChange`, `onVisibilityChange` |

---

## Checklist: building a new component

- [ ] Checked `core:designsystem` and the spec (`docs/design-system/index.html`) for a component to reuse or extend ([Design System Reuse](#design-system-reuse)).
- [ ] Design-system component: built on the right Material 3 variant; raw `Box`/`Column`/`Row` only as a fallback ([Design System Components — Material 3 First](#design-system-components--material-3-first)).
- [ ] Design-system component: named by look or function (no `App` prefix, no M3 name), own `component/<Name>.kt`, spec (`spec.js`) and Kotlin changed in the same commit, `./gradlew check` passes (`DesignSystemSpecParityTest`, `TokensParityTest`).
- [ ] Takes only the values it needs (not the screen state); actions are named lambdas (`onXClick`, `onXChange`); `modifier: Modifier = Modifier` applied once to the root.
- [ ] No local state unless purely Compose-internal.
- [ ] Clickable icons are icon buttons (`CircleIconButton` / `SquareIconButton`, or `IconButton` in the design system) with a `contentDescription` that reflects the current state.
- [ ] Icons only from `AppIcons`; a missing icon is added there (no Material Icons artifact).
- [ ] Relative sizing; spacing, elevation and corners from `Spacing`, `Elevation`, `ShapeTokens`; component constants as named `private val`s.
- [ ] Colors from `MaterialTheme.colorScheme` / `AppTheme.extendedColors`; nothing from `Color.kt` directly.
- [ ] All user-facing strings via `stringResource(Res.string.*)` from the module's `composeResources`, keys named by the pattern in [String Resources](#string-resources).
- [ ] No Android-only APIs (`R`, `LocalContext`, `android.*`) in `commonMain`; platform needs go behind `expect`/`actual`.
- [ ] Modifier extensions are plain chains or `Modifier.Node`, never `@Composable` or `composed {}`.
- [ ] Animations read in `graphicsLayer {}` / `offset {}`; no effect handlers unless Compose-internal.
- [ ] Previews for every distinct state (every UI-affecting `Boolean`/`enum` value, content variations, short *and* long text, plus dark, width and `fontScale` where they show something new), all in `AppTheme(dynamicColor = false)`, named `<Component><State>Preview`.
- [ ] Decorative elements have `contentDescription = null`; interactive ones have a role and a 48dp target; behaviour covered by a UI test (**kmp-ui-testing**).
- [ ] Visibility as narrow as possible: `private` → `internal` → `public` (only in core modules).
