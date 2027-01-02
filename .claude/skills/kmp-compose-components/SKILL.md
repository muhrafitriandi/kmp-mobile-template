---
name: kmp-compose-components
description: |
  Individual Compose Multiplatform UI components for this KMP (Android + iOS) project - parameter design (state in, named lambdas out), no local state, reusing core:designsystem first, Material 3 as the base, the design system spec in docs/design-system as the API contract, naming by look or function (PillButton, no App prefix), AppIcons instead of Material Icons, AppTheme, tokens (Spacing, Elevation, ShapeTokens), slots, modifier extensions (never composed), string resources, previews per state, and accessibility. Use it whenever writing or changing a composable that is not an Entry/Screen: buttons, cards, list items, fields, dialogs, sheets, any extracted sub-composable or design-system component. Trigger on "create a component", "composable function", "IconButton", "AppIcons", "Icons.Default", "preview", "modifier extension", "Modifier.Node", "slot API", "design system component", "spec.js", "contentDescription", "MaterialTheme.colorScheme", "string resource", "R.string", "AppTheme", or "dark mode".
---

# KMP Compose Component Patterns

Components are written with **Compose Multiplatform** in `commonMain` and are shared by Android and iOS: shared ones in `core:designsystem`, feature-only ones in `feature:<name>:presentation`. Code in `commonMain` must not reference Android-only APIs (`LocalContext`, `R`, `androidx.activity.*`, `android.*`). When a component truly needs a platform API, put a small `internal expect fun` in `commonMain` and the `actual`s in `androidMain` / `iosMain`, like `dynamicColorScheme()` ([AppTheme, theme mode and dynamic color](#apptheme-theme-mode-and-dynamic-color)).

> For `<Screen>Entry` / `<Screen>Screen` composables, see **kmp-presentation-mvi** (structure) and **kmp-compose-architecture** (screen anatomy, recomposition, state ownership, side effects); for structurally different layouts per window size, **compose-adaptive-layouts**; for form fields and validation, **kmp-form-validation**; for testing behaviour, **kmp-ui-testing**; for the approved libraries, **kmp-project-conventions** [Approved stack](../kmp-project-conventions/SKILL.md#7-approved-stack). The design-system spec mechanics are in [references/design-system-spec.md](references/design-system-spec.md).

Rules in this skill carry a level, so you know which ones are negotiable:

| Tag | Meaning |
|---|---|
| **[Compose]** | General Compose and Material 3 practice: true in any Compose codebase |
| **[KMP]** | What changes because the code must run on Android **and** iOS |
| **[Project]** | A mandatory rule of this project, often enforced by the build (`DesignSystemSpecParityTest` / `TokensParityTest` in `core:designsystem`, the version catalog, ktlint/Detekt), otherwise checked in review |

How to read its examples:
- **`(live code)`** marks code in `core:designsystem`, `core:presentation` and `:composeApp`, which every project keeps.
- **`articles`** examples (`ArticleRow`, `articles_*` strings) come from the reference feature. A project builds its first feature from it, then deletes it; the examples stay valid as the shape to copy.
- Every other name (`NoteItem`, `NoteFilterInput`, `TintedIconButton`, and strings such as `cd_delete`, `cd_edit_note`, `note_title_label`) is **illustrative**: those strings would live in the feature's own module.

Versions in use when this skill was last checked: Compose Multiplatform 1.12.2, JetBrains Material 3 1.12.0-alpha03 (Expressive). Your project's `gradle/libs.versions.toml` is authoritative; never trust a version number from this text.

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
- **[Project] Previews for every distinct state**, all with `@PreviewWrapper(AppPreviewWrapper::class)` ([Previews — Every Distinct State, Always](#previews--every-distinct-state-always)).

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
- **[Project]** Text inputs (`InputField`, `PasswordField`, `PhoneField`, `CurrencyField`, `CodeInput`) take `imeAction: ImeAction = ImeAction.Default` and `onImeAction: (() -> Unit)? = null` for the keyboard's action key; with no `onImeAction`, the key does its default (Next moves focus). They know nothing about forms: `core:presentation`'s `Form*` adapters bind them to a `FieldState` (**kmp-form-validation**).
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

**[Project]** `:core:designsystem` is the single source of truth for shared UI primitives: buttons, cards, text fields, bars, dialogs, loaders (all 58 are in the spec, `docs/design-system/index.html`). Before building a component, check it. If one exists, use it; if it's close, extend it through parameters or slots (spec and Kotlin together) rather than creating a near-duplicate in a feature.

- **[Project]** A component used by two features moves to `core:designsystem` (and into the spec); a component used by one feature stays `internal` in that feature ([Component Decomposition & Visibility](#component-decomposition--visibility)).
- **[Project] State-bound building blocks live in `core:presentation`, not in the design system.** `StatefulContent` (draws a `LoadState`), `PagedLazyColumn` (a paged list with its footers) and `UserMessageHost` (the app's message queue) know screen-state types, so they can't be in the stateless `core:designsystem` (ADR 0011, `PlacementTest`). They are drawn **only** from design-system components: a `Skeleton` of `ListRow` placeholders, `EmptyState`, `ProgressRing`, `InlineBanner` (the load-more retry row), `MessageBar`. A new look for one of those states is a design-system change (spec first), never a one-off inside `core:presentation`.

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
- **[Project]** A `<Name>Colors` slot left `Color.Unspecified` means "the theme role the spec gives it". Most M3 color functions (`CheckboxDefaults.colors`, `ListItemDefaults.colors`, `NavigationBarItemDefaults.colors`, …) treat an `Unspecified` argument the same way, so pass the slot straight through. `SwitchDefaults.colors(…)` does not: it uses the argument as the color, and `Unspecified` draws nothing. There, start from the defaults and override with `copy`, which keeps the default for an `Unspecified` value (live `LabeledSwitch`: `SwitchDefaults.colors().copy(checkedTrackColor = colors.checkedTrackColor, …)`). Before you pass an `Unspecified` slot to an M3 color function you haven't used yet, read its source, and give the component a UI test that checks the drawn colors (live `LabeledSwitchUiTest`).
- **[Compose]** Raw `Box` / `Column` / `Row` composition is the fallback, only when no M3 component can model the design. Starting from primitives means re-implementing 48dp touch targets, paddings, ripple and state layers, and accessibility semantics, and usually getting some of it subtly wrong.

This project's components follow this (live): `CircleIconButton` / `SquareIconButton` sit on the internal `IconButtonCore`, which is M3's `OutlinedIconButton` (or `OutlinedIconToggleButton` when `checked` is set) with the colors, border and expressive shapes of each `IconButtonStyle` (`Standard`, `Filled`, `Tonal`, `Outlined`) passed in, one base for all four so pressed and checked shape morphs behave the same; `ContentCard` is `ElevatedCard` / `Card` / `OutlinedCard` per `CardStyle`; `ConfirmDialog` is an `AlertDialog`. The example below shows only the principle:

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

**[Project]** Every icon comes from `AppIcons` (`core:designsystem`, `icon/AppIcons.kt`, about 70 icons). This project has **no Material Icons artifact** (`material-icons-core` / `-extended` are in neither the version catalog nor any convention plugin), so `Icons.Default.*` doesn't compile. Adding one would be a catalog change and an ADR; add the missing vector to `AppIcons` instead.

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
```

```kotlin
// Usage (illustrative string)
Icon(painter = AppIcons.Edit, contentDescription = stringResource(Res.string.cd_edit_note))
```

- **[KMP]** Icons are Android vector drawable XML files in `core/designsystem/src/commonMain/composeResources/drawable/` (`ic_<name>.xml`). The same file works on iOS; no separate iOS asset is needed.
- **[Project]** The design system's `Res` is `internal`, so features reach icons only through `AppIcons`.
- **[Project] Seeing them all:** open `icon/AppIconsPreview.kt` in Android Studio's split view. It shows every drawable with its `AppIcons` name, and a new icon appears by itself. Resource Manager doesn't show `composeResources`.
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
```

```kotlin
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

- **[Project]** `Color.kt` (`LightColors`, `DarkColors`, the extended colors) and `Type.kt` (`AppTypography`) are **generated** from the spec's Kotlin export. Regenerate them, never edit them by hand; `TokensParityTest` fails when code and spec differ. A new `background` also goes into the launch screens (Android `splash_background` in `androidApp/src/main/res/values[-night]/colors.xml`, iOS `LaunchBackground.colorset`); `SplashColorsParityTest` fails until it does.

### AppTheme, theme mode and dynamic color

**[Project]** `AppTheme(themeMode, dynamicColor, shimmerEffect)` (`core:designsystem`, `theme/AppTheme.kt`) is the only place that picks a color scheme: Material 3 Expressive, with `AppTheme.extendedColors` for success, warning and info. `App()` uses the defaults (system mode, dynamic color); previews and UI tests use `AppTheme(dynamicColor = false)`. Dynamic color exists only on Android 12+, so never rely on it in a design decision. Full detail: [references/theme.md](references/theme.md).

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
| `private` | Used only in the same file (live: `ArticleRow`, `ArticleListMenu` in `ArticleListScreen.kt`) |
| `internal` | Used across files of one feature module (live: `ArticleListScreen`, `SampleArticles`) |
| public (no modifier: Kotlin's default) | Only in `core:designsystem` (components) and `core:presentation` (shared helpers) |

When in doubt, start `private` and widen only when reuse actually happens.

---

## Modifier Extensions

**[Compose]** Write modifier extensions as plain functions that chain existing modifiers. When a modifier needs its own state or animation, implement it with `Modifier.Node` (a `ModifierNodeElement` + `Modifier.Node`). Never make a modifier extension `@Composable`, and never use `composed {}`: both tie it to composition, and `composed` allocates on every recomposition. **[Project]** This project has no `composed` anywhere.

```kotlin
// core/designsystem — component/ChatBubble.kt (live code): a plain extension over an existing modifier
private fun Modifier.replyBar(color: Color): Modifier = drawBehind {
    val width = ReplyBarWidth.toPx()
    val x = if (layoutDirection == LayoutDirection.Ltr) 0f else size.width - width
    drawRect(color, Offset(x, 0f), Size(width, size.height))
}
```

```kotlin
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
- **[Project]** A count uses `<plurals>` (`pluralStringResource(Res.plurals.x, count, count)` in a composable, `UiText.Plural` in state), never an `if` on the count. Each locale lists its own quantities (Indonesian has only `other`); `LocalizationTest` requires an `other` item everywhere and the default `other`'s placeholders (live: `articles_list_end`).
- **[Project] Every string ships in every locale.** The app ships English (`values/`) and Indonesian (`values-id/`). A new string goes into both in the same change; `LocalizationTest` (`:architecture-test`) fails on a missing key, other placeholders, another array size or a plural without `other`, and on a module with strings but no `values-id/`. The one list of the app's languages is the enum `AppLanguage` (`core:common`, `locale/`; the first is the default). A new language goes there, with its code and its own name, into iOS `CFBundleLocalizations` (`Info.plist`) and into Android's `locales_config.xml` (`androidApp`), or the systems won't offer it; `LocalizationTest` then asks for its `values-<code>/` in every module and fails when either list differs.
- **[Project] The user picks the app's language in the app** ([ADR 0039](../../../docs/adr/0039-app-language.md)): `LanguageSetting` (`core:platform`) holds the choice, null follows the phone, and `select(language)` changes texts, dates, numbers and `Accept-Language` at once on every supported version. A list of languages comes from `AppLanguage.entries` and `ownName` (live: the settings sample), never from a feature. A text, date or number follows it through `stringResource`, `LocaleFormat` or `MoneyFormat`, never through a value that outlives the change. Logic that differs per language uses `CurrentLanguage` (**kmp-clean-architecture** [Language-specific logic](../kmp-clean-architecture/SKILL.md#language-specific-logic)).
- **[KMP]** Before version 17, Android reports Indonesian with its old code `in`; Android 17 and iOS with `id`, and Compose resources match the code as is. A module writes `values-id/` only: the CMP convention plugin builds `values-in/` from it (and `iw` from `he`, `ji` from `yi`; `ComposeResourcesConfig.LEGACY_LOCALE_CODES`). `LocalizationTest` fails on a hand-written `values-in/`, and the device test `LegacyLocaleResourcesTest` (`core:designsystem`) reads Indonesian under `in`.

String names follow one pattern, so a key tells you where it's used:

| Kind | Pattern | Example |
| --- | --- | --- |
| Screen text | `<feature>_<screen>_<purpose>` | `articles_list_empty_title`, `articles_detail_not_found_back` |
| Text shared by a feature's screens | `<feature>_<purpose>` | `articles_source_and_date` |
| Validation message | `<feature>_validation_<field>_<rule>` | `auth_validation_username_too_short` (illustrative) |
| Feature error | `<feature>_error_<case>` | `articles_error_subscription` (illustrative) |
| Shared (in `core:presentation` / `core:designsystem`) | `common_<purpose>`, `error_<case>` | `common_retry`, `common_character_counter`, `error_no_internet` |
| Content description | `cd_<purpose>` | `cd_loading`, `cd_clear_search` |

- **[Project] The back arrow says one shared word.** A `TopBar` with `AppIcons.ArrowBack` passes `navigationContentDescription = stringResource(TopBarDefaults.backContentDescription)` (`cd_back` in `core:designsystem`); a feature never adds its own "Back" content description. Tests find the button with `getString(TopBarDefaults.backContentDescription)`. Visible text that happens to say "Back" (an empty state's button) is the screen's own copy, `<feature>_<screen>_<purpose>` (live: `articles_detail_not_found_back`).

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

## Loading placeholders (shimmer)

**[Project]** A shimmer is a `ShimmerEffect` (`component/Shimmer.kt`), one shared animation and the elements it covers. Nobody draws gradients or runs an animation for a placeholder:

```kotlin
// core/designsystem — component/Shimmer.kt (live code, signatures)
@Composable
fun rememberShimmer(effect: ShimmerEffect = AppTheme.shimmerEffect, colors: ShimmerColors = ShimmerDefaults.colors()): ShimmerState {

fun Modifier.shimmer(shimmer: ShimmerState?, shape: Shape = ShimmerDefaults.shape): Modifier = if (shimmer == null) {
```

- **Presets:** `ShimmerEffect.Sweep(colors, durationMillis, delayMillis, easing, direction, angle, highlightWidth)` moves a band across each placeholder (`colors` are the band's; a rainbow is a list of colors), `Pulse(color, durationMillis, easing)` fades the whole placeholder to the highlight and back, `None` stays the base color (reduced motion). A custom effect implements only `brush(progress, size, base, highlight)` (and `cycleMillis` to change its pace).
- **The theme sets the default:** `AppTheme(shimmerEffect = …)` (default `Sweep()`), read as `AppTheme.shimmerEffect`. Pass an effect to one shimmer only when that one differs.
- **One animation per skeleton:** `rememberShimmer` runs one clock, shared by every `Modifier.shimmer(shimmer)` it is passed to, so the skeleton moves as one. An effect that doesn't move (`None`) runs none.
- **Any element becomes a placeholder:** `Modifier.shimmer(shimmer)` keeps the element's size and place, draws the shimmer in `shape` instead of its content, and hides it from screen readers; with `null` the element is drawn as usual. The skeleton's container says "Loading" once (`cd_loading`).
- **A skeleton is the real layout:** a loading list draws its own row in its placeholder mode, with sample text, inside `Skeleton { shimmer -> … }` (`layout/Skeleton.kt`: one shared shimmer, "Loading" once, rows past its bounds cut off). `ListRow(shimmer = shimmer)` keeps its layout and draws each line of its texts as a shimmer line; the row's own leading or trailing content takes `Modifier.shimmer(shimmer, shape)`. A row component of a feature gets the same `shimmer: ShimmerState? = null` parameter (live: `ArticleRow` and `ArticleListSkeleton` in `ArticleListScreen.kt`), so the skeleton lines up with a loaded row and can't drift from it. There are no fixed skeleton layouts.
- `Shimmer` (a block, an avatar, lines of text, for a placeholder with no real layout to borrow) is built on the same two calls.

---

## Previews — Every Distinct State, Always

**[Project]** Every component ships with previews that show **every distinct state it can render**, not just the happy path. A state is distinct whenever the component looks different. Enumerate them from its inputs and environment:

- **Each value of every UI-affecting `Boolean` / `enum` parameter**: `selected` true *and* false, `enabled` true *and* false, each enum entry. If two booleans both change the look, preview the meaningful combinations.
- **Each content variation**: empty, one item, many; loading, error, success; short *and* long text that wraps or truncates.
- **Width and font scale** when the layout can reflow: `@Preview(widthDp = 320)` / `@Preview(widthDp = 840)`, and `@Preview(fontScale = 2f)` when large text could break it.
- **Dark theme and font scale** come from the representative preview's `@PreviewLightDark` + `@PreviewFontScale` (below). Add a separate one only for a state that looks different in the dark and isn't in the representative preview.

How this project writes them (every preview in `core:designsystem` and the features follows this; Konsist: `CodingRulesTest.previews_useAppPreviewWrapper_neverAnInlineTheme`):

- **[Project] Grouping:** all values of **one** enum may share one preview, laid out with `entries.forEach` so variants compare side by side. Each other state (disabled, checked, long text, empty, a width or font scale) gets its own `@Preview` function. No `PreviewParameter`.
- **[Project] Theme:** every preview carries `@PreviewWrapper(AppPreviewWrapper::class)` (`core:designsystem`, `preview/AppPreviewWrapper.kt`), which renders it in `AppTheme(dynamicColor = false)`: the spec's colors, not the wallpaper colors of the machine that renders it, on a `Surface`, so the text is readable in both themes. Never write the theme call inline.
- **[Project] Which preview set goes where:**

  | Preview | Annotations |
  | --- | --- |
  | One representative preview per component (usually the first: all variants side by side) | `@PreviewLightDark` + `@PreviewFontScale`, + `@PreviewRtl` when it draws or gestures by direction |
  | Every other component preview | `@Preview` (with `widthDp`, `fontScale`, `locale` when that state needs it) |
  | A screen's content state (`<Screen>ContentPreview`) | `@PreviewScreenSizes` + `@PreviewFontScale` + `@PreviewLightDark` + `@PreviewRtl` |
  | A screen's other states (loading, empty, error) | `@Preview` |

  Light/dark and font scale on every variant would mean hundreds of renders for little extra information.
- **[Project] A component with a window of its own** (dialog, sheet, menu) needs help to show up: Android Studio sizes a preview by the layout, where a window takes no space, and shows only the first frame, before an opening animation. `BottomSheet` and `PopupMenu` draw themselves in place when `LocalInspectionMode` is on, so everything built on them just works (`PreviewUiTest`). A dialog needs a screen around it: put it in a `Box(Modifier.fillMaxSize())` (`ConfirmDialog`). A preview that shows as an empty strip is a missing preview.
- **[Project] Samples look like real use:** a `CornerBadge` on a picture, badges far enough apart, messages of one sender grouped. What overlaps in the preview is what someone copies.
- **[Project] Names:** `internal fun <Component><State>Preview()`, with a block body.
- **[Project] Sample data:** realistic, short literals. Previews are the one place where hardcoded text is fine (they aren't shipped UI). Padding around the sample uses `Spacing` tokens.
- **[KMP]** Previews live in `commonMain`, next to the component, with `androidx.compose.ui.tooling.preview.Preview` (`ui-tooling-preview` from `cmp.library`; Android Studio renders them through the Android target, iOS ships nothing extra). The common annotation has `name`, `group`, `widthDp`, `heightDp`, `locale`, `fontScale`, `showBackground`, `backgroundColor`, `showSystemUi`, `uiMode`, `device`, `apiLevel` and `wallpaper`; prefer the ones that mean the same on both platforms (`widthDp`, `heightDp`, `fontScale`, `locale`) and drive the theme through `AppTheme`.

```kotlin
// core/designsystem — component/ContentCard.kt (live code)
@PreviewLightDark
@PreviewFontScale
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun ContentCardStylesPreview() {
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
        CardStyle.entries.forEach { ContentCard(style = it, title = "Glacier hike", body = "6.4 km loop · 3 h. Early-bird price until Friday.") }
    }
}

@Preview
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun ContentCardDisabledPreview() {
    ContentCard(modifier = Modifier.padding(Spacing.L), title = "Sold out", body = "Next date opens in May.", onClick = {}, enabled = false)
}
```

```kotlin
// Illustrative — the extra previews a component adds when they show something new
@Preview(name = "Long title")
@PreviewWrapper(AppPreviewWrapper::class)
@Composable
internal fun NoteItemLongTitlePreview() {
    NoteItem(title = "Quarterly planning sync with the whole product and design org", formattedDate = "Mar 15, 2026", onNoteClick = {}, onDeleteClick = {})
}

// Same shape for the others: @Preview(name = "Expanded width", widthDp = 840) → NoteItemWidePreview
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

## Right to left

Compose mirrors layouts on its own in a right-to-left locale (Arabic, Hebrew, Persian). The template ships no RTL language, but its components and screens must stay correct for a project that adds one:

- **[Compose]** Write directions as start and end, never left and right: `padding(start = …)`, `Alignment.Start`, `Arrangement.Start`, `TextAlign.Start`. `Row`, `LazyRow` and the Material components mirror by themselves.
- **[Compose]** Drawing and gestures don't mirror. Read `LocalLayoutDirection.current` wherever a component clips, draws or drags by direction. `RatingBar` fills from the start edge (`RatingMath.fillSpan`, unit-tested), and `SwipeRevealRow` reverses its drag.
- **[Project]** Icons that point somewhere carry `android:autoMirrored="true"` in their vector XML (`ArrowBack`, `ChevronLeft` / `ChevronRight`, `Send`, `Trending*`, `DirectionsRun`, `ReceiptLong`, the set Material mirrors). Compose resources reads the attribute on both platforms. `DirectionalIconsTest` fails when an icon loses it, for example after regenerating the drawables from the spec, or gains it by mistake. A new directional icon gets the attribute and an entry in that test.
- **[Project]** `@PreviewRtl` (`core:designsystem`, `preview/`) renders a preview with `locale = "ar"`. Put it on every screen's content preview and on the representative preview of every component that draws or gestures by direction (see the table in "Previews"). The strings fall back to English, and the layout mirrors.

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

- **[Compose]** Interactive elements need a touch target of at least 48dp (M3 components and the design system's buttons give it by default) and a semantics role when built from primitives (`Modifier.clickable(role = Role.Button)`, `toggleable`, `selectable`). On Android, the UI tests check this automatically (`enablePlatformAccessibilityChecks`, **kmp-ui-testing**). A control smaller than 48 dp puts `Modifier.minimumInteractiveComponentSize()` **outermost**, before its `size(…)`: behind an explicit size it can't grow, and the touch-target check fails (live: `IconButtonCore`, `CalendarStrip`, `ColorSwatchPicker`, `QuantityStepper`). Several targets inside one small icon (`RatingBar`'s half steps) become one target that reads the tap position.
- **[Compose]** A screen's title is a heading (`Modifier.semantics { heading() }`), so screen readers can jump to it: `TopBar`'s title and `SectionHeader` set it, and a title inside the content (the article detail) sets it itself.
- **[Project]** Check every screen at the largest font scale: the screens' content previews carry `@PreviewFontScale`, which includes 200%.
- **[Project]** A word is never broken in two and never cut off, also at 200% text. Text wraps between words, so give it room first: let the row wrap or scroll, use `heightIn(min = …)`, or put parts below each other (live: `CouponTicket`). Where the room can't grow, `TextFit.kt` in `core:designsystem` has the tools, and a component uses one of them instead of its own `sp` calculation:
  - labels in places of one width that the parent decides (`SegmentedControl`, `BottomNavBar`): `Modifier.shrinkTogether(labels, style)`, the largest size at which all of them fit, the same for all;
  - labels in a place of a known size (`CalendarStrip`, `SwipeRevealRow`): `LimitedTextSize(textSizeThatFits(…))`;
  - a label that may wrap (the buttons): `Modifier.keepWordsWhole()`, smaller only where its longest word doesn't fit;
  - something that stays in one piece (`Countdown`, the number of `StatCard`): `Modifier.shrinkToFit()`;
  - initials or a number in a circle (`Avatar`, `StepIndicator`): `MarkText`, which doesn't grow, like an icon;
  - a label on something that doesn't grow (`CountBadge`): `LimitedTextSize(max)`.

  Decide by measuring, never by the text size: "above 130% the parts go below each other" also hits the wide screen where they fit beside each other. `CouponTicket` asks its body for its longest word (`minIntrinsicWidth`) and stacks only when that doesn't fit. A component looks the same as at normal size for as long as it can.

  Pass sizes down, not alignment lines up: measure the text first (`lineHeight`, `textWidths`) or let one `Layout` own all the parts (`CouponTicket`). When a parent asks a child with content of its own for an alignment line, Compose draws that content right after a change of size but keeps reporting its old position, to TalkBack too. A layout of your own gets a `*UiTest` that changes the text size or the width and checks the positions (`LargeTextUiTest`), because previews never show a change.

  Alignment and spacing come from `docs/design-system` (`components.js` and `components.css`), not from what looks balanced: render the spec beside the preview before changing either. A marker or an icon next to several lines (`Timeline`, `InlineBanner`) starts at the top of the text and is never centered on it; `Modifier.centerBeside` moves it down only where large text makes the first line higher than the marker.

  Making room for text never removes something else, such as the check of a selected segment, and never needs `BoxWithConstraints`: that crashes in a parent that asks for its content's size (`IntrinsicSize`). `LargeTextUiTest` covers both.
- **[Compose]** A decorative image says why it has no description in a comment (`// Decorative: the title says what the article is.`), so a reviewer doesn't add one.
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
| Dark preview via `uiMode = UI_MODE_NIGHT_YES`, or a `ThemeMode.DARK` copy of a preview | `@PreviewLightDark` on the representative preview |
| `MaterialTheme { … }` / `AppTheme(…)` written inside a preview | `@PreviewWrapper(AppPreviewWrapper::class)` |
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
| Previews | `internal fun <Component><State>Preview()` | `ContentCardDisabledPreview` |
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
- [ ] Previews for every distinct state (every UI-affecting `Boolean`/`enum` value, content variations, short *and* long text, plus a width where it shows something new), all with `@PreviewWrapper(AppPreviewWrapper::class)`, the representative one with `@PreviewLightDark` + `@PreviewFontScale`, named `<Component><State>Preview`.
- [ ] Decorative elements have `contentDescription = null`; interactive ones have a role and a 48dp target; behaviour covered by a UI test (**kmp-ui-testing**).
- [ ] Visibility as narrow as possible: `private` → `internal` → public (only in core modules; public is the default, so no modifier). In `core:designsystem` a public declaration has a KDoc, `@property` for each constructor property (Detekt, [ADR 0018](../../../docs/adr/0018-public-api-surface.md)).
