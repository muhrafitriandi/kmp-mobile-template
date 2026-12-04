---
name: kmp-compose-components
description: |
  Building individual Compose Multiplatform UI components for Kotlin Multiplatform (Android + iOS) — IconButton wrapping, project icon objects, previews per state, parameter design, sizing with relative modifiers, theme colors, design system reuse, Material 3 as the base for design-system components, component decomposition, string resources and their naming rule, AppTheme with theme mode and dynamic color, the LoadingOverlay, the design system spec in docs/design-system as the API contract and the component naming rule (PillButton, BoxButton; no App prefix), animations in graphicsLayer, slot composables, and modifier extensions. Use this skill whenever writing or modifying a composable function that is NOT an Entry/Screen-level composable: buttons, cards, list items, toolbars, input fields, bottom sheets, dialogs, or any extracted sub-composable. This skill applies every time you write raw Compose UI code for a component — even small ones. For Entry/Screen composables, use kmp-presentation-mvi instead. Trigger on phrases like "create a component", "composable function", "IconButton", "Icon composable", "preview", "modifier extension", "slot API", "design system component", "shared button", "custom icon button", "design-system icon button", "wrap Material 3", "FilledTonalIconButton", "top app bar component", "text field component", "tab layout component", "dropdown menu component", "confirmation dialog component", "contentDescription", "fillMaxWidth", "MaterialTheme.colorScheme", "extract composable", "reusable composable", "string resource in composable", "string naming", "AppTheme", "dark mode", "dynamic color", "loading overlay", "component", or "Compose UI".
---

# KMP Compose Component Patterns

Components are written with **Compose Multiplatform** in `commonMain` and are shared by Android and iOS. Code in `commonMain` must not reference Android-only APIs (`LocalContext`, `R`, `androidx.activity.*`, `android.*`). When a component truly needs a platform API, put a small `internal expect fun` in `commonMain` and the `actual`s in `androidMain` / `iosMain`, like `dynamicColorScheme()` in `core:designsystem` (§AppTheme).

How to read the examples: **(live code)** marks code from `core:designsystem` / `:composeApp`, which every project keeps. `NoteItem`, `NoteFilterInput`, `TintedIconButton` and other feature names are **illustrative**.

## Scope

This skill applies to every composable that is **not** an Entry or Screen composable. If you are creating or modifying `<Screen>Entry` or `<Screen>Screen`, use **kmp-presentation-mvi** (structure) and **kmp-compose-architecture** (recomposition, state ownership, side effects) instead.

Adaptive layout (window size classes, scaffold layout) is a screen-level concern — individual components should be flexible enough to fill whatever space they're given without being aware of the device form factor. For structurally different layouts across device configurations, see **compose-adaptive-layouts**.

---

## Parameter Design

Composables receive only the parameters they actually need — never the entire screen state data class. This keeps components reusable and testable, and limits the blast radius of recompositions to only what changed.

Actions bubble up via properly named lambdas that describe what happened, not what the caller should do:

```kotlin
// Good — accepts only what it needs, descriptive lambdas
@Composable
fun NoteItem(
    title: String,
    formattedDate: String,
    onNoteClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
)

// Bad — takes the whole screen state, generic lambda
@Composable
fun NoteItem(
    state: NoteListUiState,
    onEvent: (NoteListUiEvent) -> Unit,
    modifier: Modifier = Modifier
)
```

The `modifier` parameter should always be included and default to `Modifier`. Place it after required parameters.

---

## No Local State

Never hold local state in composables unless it is purely Compose-internal — things like focus state, scroll position, or animation state that have no meaning outside the composable. Domain or screen-specific state always comes in as a parameter, and user interactions always bubble up via lambdas.

```kotlin
// Bad — holding domain state locally
@Composable
fun NoteItem(note: NoteUiModel) {
    var isExpanded by remember { mutableStateOf(false) } // belongs in ViewModel
    // ...
}

// Good — state comes in, action goes out
@Composable
fun NoteItem(
    note: NoteUiModel,
    isExpanded: Boolean,
    onExpandToggle: () -> Unit,
    modifier: Modifier = Modifier
)

// Acceptable — purely Compose-internal state
@Composable
fun NoteFilterInput(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    // isFocused only drives visual styling, not business logic
}
```

(For a real search box, use the design system's `SearchField`: the caller owns the query, the component owns only focus and visuals.)

---

## IconButton Wrapping

Every clickable icon must be wrapped in an `IconButton`. Bare `Icon` with a `Modifier.clickable` misses the minimum touch target (48dp) and the ripple indication that users expect. Always provide a `contentDescription` via string resources. Use the default `IconButton` size — no hardcoded modifier size unless the requirements explicitly demand a specific dimension.

When the icon's purpose can change (e.g., a toggle), the `contentDescription` should reflect the current state:

```kotlin
// Good — IconButton with conditional contentDescription (the pattern PasswordField uses)
IconButton(onClick = onToggleVisibility) {
    Icon(
        painter = if (isVisible) AppIcons.VisibilityOff else AppIcons.Visibility,
        contentDescription = stringResource(
            if (isVisible) Res.string.cd_hide_password
            else Res.string.cd_show_password
        )
    )
}

// Bad — bare icon with clickable, no touch target, no ripple
Icon(
    painter = AppIcons.Visibility,
    contentDescription = null,
    modifier = Modifier.clickable { onToggleVisibility() }
)

// Bad — hardcoded size on IconButton (use the 48dp default)
IconButton(
    onClick = onDelete,
    modifier = Modifier.size(32.dp)  // don't do this
) {
    Icon(
        painter = AppIcons.Delete,
        contentDescription = stringResource(Res.string.cd_delete)
    )
}
```

In feature code, prefer the design system's icon buttons (`CircleIconButton`, `SquareIconButton`) over a raw `IconButton`: they already follow this rule and the spec's sizes.

---

## Icons — Project Icon Object First

Every icon comes from the project's icon object, `AppIcons` in `:core:designsystem` (`icon/AppIcons.kt`, about 70 icons). The template has **no Material Icons artifact** (`material-icons-core` / `-extended` are not in the version catalog or any convention plugin), so `Icons.Default.*` doesn't compile. Adding one would be a catalog change and an ADR; add the missing vector to `AppIcons` instead.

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

// Usage
Icon(
    painter = AppIcons.Edit,
    contentDescription = stringResource(Res.string.cd_edit_note)
)
```

Icon vectors are Android vector drawable XML files in `core/designsystem/src/commonMain/composeResources/drawable/` (`ic_<name>.xml`). The same format works on iOS; no separate iOS asset is needed. `Res` here is the design system module's generated `Res` class, which is `internal`, so features reach icons only through `AppIcons`.

To add an icon: check `AppIcons` for an equivalent first. Otherwise take the SVG (from the app's Figma file, or Material Symbols for a standard glyph), convert it to a vector drawable (Android Studio: *New → Vector Asset*), save it as `ic_<name>.xml` in that folder, and add a `val <Name>: Painter` to `AppIcons`, keeping the alphabetical order.

---

## Sizing

Prefer relative modifiers over hardcoded dimensions. Hardcoded sizes break on different screen densities and font scale settings, and make components rigid when they should be flexible. Only use `Modifier.height()`, `Modifier.width()`, or `Modifier.size()` when the dimension is a true design constant that never changes.

**Prefer:**
- `fillMaxWidth()`, `fillMaxHeight()`, `fillMaxSize()` — fill available space
- `weight()` inside `Row`/`Column` — proportional distribution
- `aspectRatio()` — maintain proportions
- `widthIn(min, max)`, `heightIn(min, max)` — constrained ranges
- `wrapContentWidth()`, `wrapContentHeight()` — size to content

```kotlin
// Good — relative sizing
Row(modifier = Modifier.fillMaxWidth()) {
    Text(
        text = title,
        modifier = Modifier.weight(1f)
    )
    IconButton(onClick = onDeleteClick) {
        Icon(
            painter = AppIcons.Delete,
            contentDescription = stringResource(Res.string.cd_delete)
        )
    }
}

// Bad — hardcoded width that breaks on different screens
Row(modifier = Modifier.width(360.dp)) {
    Text(
        text = title,
        modifier = Modifier.width(280.dp)
    )
}
```

---

## Colors from Theme

Always load colors from `MaterialTheme.colorScheme`, or `AppTheme.extendedColors` for success / warning / info. Never reference `LightColors` / `DarkColors` or other values from `Color.kt` directly: those are theme definitions, not for direct use in composables. A color that looks right in light theme will be wrong in dark theme (and with dynamic color) if hardcoded.

```kotlin
// Good — theme-aware
Text(
    text = title,
    color = MaterialTheme.colorScheme.onSurface
)

Surface(color = MaterialTheme.colorScheme.surfaceVariant) {
    // ...
}

// Bad — hardcoded, breaks in dark theme
Text(
    text = title,
    color = Color(0xFF1C1B1F)
)
```

```kotlin
// Success, warning and info have no M3 color role: they come from the extended colors
Icon(painter = AppIcons.CheckCircle, contentDescription = null, tint = AppTheme.extendedColors.success)
```

`Color.kt` (`LightColors`, `DarkColors`, the extended colors) and `Type.kt` (`AppTypography`) are **generated** from the design system spec's Kotlin export (§Design System Spec). Regenerate them, never edit them by hand; `TokensParityTest` fails when code and spec differ.

### AppTheme, theme mode and dynamic color

`AppTheme` (in `:core:designsystem`, `theme/AppTheme.kt`) is the only place that picks a color scheme:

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
// androidMain: Android 12+ (API 31) → dynamicDarkColorScheme / dynamicLightColorScheme(LocalContext.current), else null
// iosMain:     null (iOS has no wallpaper-based colors)
```

- The theme is **Material 3 Expressive** (`MaterialExpressiveTheme`, expressive motion), on the Material 3 version in the catalog.
- `:composeApp`'s `App()` wraps everything in `AppTheme { … }` with the defaults (system mode, dynamic color). When the app gets a settings store (`kmp-data-layer` §DataStore), `App()` reads the user's `ThemeMode` from it and passes it in. Composables never read settings themselves.
- Previews wrap content in `AppTheme(dynamicColor = false)`, so they show the spec's colors on every machine (§Previews).

### Tokens

Spacing, elevation, shapes and state opacities are tokens in `core:designsystem` (`theme/Tokens.kt`, `theme/ShapeTokens.kt`), mirroring the spec's `tokens.css`. Use them instead of raw values:

| Token | Values | Use for |
| --- | --- | --- |
| `Spacing` | `None`, `Xxs` (2dp), `Xs` (4), `S` (8), `M` (12), `L` (16), `Xl` (24), `Xxl` (32), `Xxxl` (48) | padding, gaps, `Arrangement.spacedBy` |
| `Elevation` | `Level0` … `Level5` (0, 1, 3, 6, 8, 12dp) | tonal / shadow elevation |
| `ShapeTokens` / `MaterialTheme.shapes` | `None`, `ExtraSmall` … `ExtraExtraLarge`, `Full` | corners (`AppShapes` maps them into the theme) |
| `StateOpacity` | `HOVER`, `FOCUS`, `PRESSED`, `DRAGGED`, `DISABLED_CONTENT`, `DISABLED_CONTAINER` | custom state layers and disabled looks |

```kotlin
Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.S)) { /* … */ }
```

A size that is a true design constant of one component (an indicator's diameter) is a `private val` in that component's file, not a literal at the call site.

---

## Design System Reuse

Before building a component from scratch, check `:core:designsystem` for existing composables that can be reused or extended. The design system module is the single source of truth for shared UI primitives — buttons, cards, text fields, toolbars, and other building blocks.

If a suitable composable exists, use it. If it's close but not quite right, consider whether extending it (via parameters or slots) serves the project better than creating a new one.

---

## Design System Spec — the API contract

`docs/design-system/` is the approved spec of `:core:designsystem` (open `index.html`; how it works: its `README.md`). It's an interactive playground: every component, parameter, enum entry, range and default in `docs/design-system/scripts/spec.js` exists in the Kotlin API with the same name, and nothing else does. If the playground offers sizes A, B and C, the component supports exactly A, B and C. A parity test in `core:designsystem` reads `spec.js` and fails on any difference. Change the spec and the Kotlin component in the same commit, never one of them alone.

A parameter no playground control can express (a value range, a set of dates, an optional callback) goes in the component's `kotlinOnly` array in `spec.js`. It has no control and isn't in the snippet, but it is in the API table and the parity test checks it. The opposite, a control that only poses the preview (how far `SwipeRevealRow` is swiped), is marked `"previewOnly": true`: it is not part of the Kotlin API. Each component lives in its own `<Name>.kt` file in `core/designsystem/.../component/`: the parity test (`DesignSystemSpecParityTest`, host test) finds it as `<Name>Kt`. The one exception to "everything is in the spec": adaptive layouts (`Adaptive<Purpose>Layout`) live in the `layout/` package, not `component/`, and are not spec components, because the playground can't simulate a window size (**compose-adaptive-layouts**). Shared building blocks (`ButtonCore.kt`, `IconButtonCore.kt`, `InputFieldCore.kt`, `ButtonTokens.kt`) are `internal`. Put pure logic (scoring, masks, rounding) in an `internal` class or object and unit-test it; tap handling that reads the pointer position (`pointerInput`) makes Kover measure the whole component file, so prefer `clickable` targets.

**Naming:** components are named after what they look like or do: `PillButton` (fully rounded), `BoxButton` (rounded rectangle), `CircleIconButton`, `InputField`, `BottomNavBar`, `MessageBar`, `LoadingOverlay`. Never a project prefix (`App…`), and never a Material 3 name (`Button`, `Card`, `Checkbox`), so a component and its M3 base can be used in the same file. `AppTheme` and `AppIcons` are the theme and the icon object, not components.

**API shape** (every component, mirroring M3):
- Required content and callbacks first (`text`, `icon`, `onClick`), then `modifier: Modifier = Modifier` as the first optional parameter. A component with no required parameter starts with `modifier` (`ContentCard`, `LoadingOverlay`).
- Then the optional content, state and look: `style` / `size` / `type` enums, optional icons or slots, `checked` / `selected`, `enabled` (live order in `BoxButton`: `text, onClick, modifier, style, size, leadingIcon, trailingIcon, checked, enabled, colors, …`).
- Last, the overrides that default to tokens:
  - `colors = <Name>Defaults.colors(...)` from color roles, never raw colors
  - `textStyle` from the type scale
  - `contentPadding`, `shape` (the spec's `cornerRadius` control; a spec parameter whose Kotlin name differs carries `"kotlinName"`), `elevation`, `border = BorderStroke(...)`, `iconSize`
- Shared vocabularies are defined once: `ComponentSize { ExtraSmall, Small, Medium, Large, ExtraLarge }` (`ButtonTokens.kt`) for buttons, icon buttons, avatars, the quantity stepper and slider tracks; `StatusTone { Neutral, Info, Success, Warning, Error, Brand }` for every status component.

**Beyond Material 3:** components outside the M3 catalog are welcome when apps need them (for example `Shimmer`, `Avatar`, `StatusTag`, `CurrencyField`, `QuantityStepper`, `SwipeRevealRow`, `ChatBubble`). The full, current list is the table in `docs/design-system/README.md` §Custom components. They follow every rule above and are built from M3/Compose primitives; the spec marks them **Custom** and names their base.

**Typography and semantic colors** come from the spec too:
- `AppTypography` is generated from the typography playground (Foundations → Typography → Export to Kotlin: fonts, scale, weights, per-role overrides, Expressive emphasized styles).
- Success, warning and info roles are `AppTheme.extendedColors` (Color → Export to Kotlin), never hardcoded greens and ambers.
- `LightColors` / `DarkColors` come from the Color page's theme, generated either from a **seed** or from the **brand color**. Brand mode has Exact / Accessible / Tonal fidelity and an on-color choice, applied to the light and the dark scheme alike. Never hand-pick role colors: change the theme settings and export again, and keep the contrast report passing.
- **Money is a `Long` of minor units, never a `Double`.** It's formatted only by the design system's `MoneyFormat` (`money/MoneyFormat.kt`, currency presets + overrides, see `docs/design-system/README.md` §Money). `CurrencyField`, `ReceiptSummary` and `StatCard` use it, and so does any screen that shows a price.

**Changing the design system:** edit the spec (playground, `spec.js`) and the Kotlin component in the same commit, then run `./gradlew check` (it runs `DesignSystemSpecParityTest` and `TokensParityTest`). Steps: `docs/design-system/README.md` §Changing the design system.

---

## Design System Components — Material 3 First

A *design system component* is a fundamental, app-wide UI primitive that lives in `:core:designsystem` and is consumed by every feature module — buttons, icon buttons, floating action buttons, tab layouts, top app bars, text fields, drop-down menus, confirmation dialogs. The previous section covers using them; this one covers building them.

When building one, the base **must** be a Material 3 composable. Pick the right M3 variant before customizing — a custom icon button with a background tile starts from `FilledTonalIconButton` (or `FilledIconButton` / `OutlinedIconButton`), not a plain `IconButton` wrapped in a `Box`. A custom segmented selector starts from `PrimaryTabRow` / `SecondaryTabRow` + `Tab` (as the template's tab components do; plain `TabRow` is deprecated), not a `Row` of `Box`es. A custom destructive prompt starts from `AlertDialog`, not a `Surface` built up by hand. Customize the M3 base via its own parameters — `colors`, `shape`, `border`, `contentPadding`, slot content — before reaching for anything lower-level.

Raw `Box` / `Column` / `Row` composition is the fallback, used only when no M3 component can structurally model the design. Starting from primitives means re-implementing what M3 already gives you for free: real 48dp touch targets, correct internal paddings and spacings, ripple/state-layer behavior, and tested accessibility semantics — and usually getting some of it subtly wrong.

The template's own components follow this: `CircleIconButton` / `SquareIconButton` sit on the internal `IconButtonCore`, which is M3's `OutlinedIconButton` (or `OutlinedIconToggleButton` when `checked` is set) with the colors, border and expressive shapes of each `IconButtonStyle` (`Standard`, `Filled`, `Tonal`, `Outlined`) passed in, one base for all four so pressed and checked shape morphs behave the same; `ContentCard` is `ElevatedCard` / `Card` / `OutlinedCard` per `CardStyle`; `ConfirmDialog` is an `AlertDialog`. Their real signatures follow the spec's API shape (`style`, `size`, `checked`, `colors`, …). The example below shows only the principle:

```kotlin
// Good (illustrative, simplified) — a circular tinted icon button wraps the right M3 variant
@Composable
fun TintedIconButton(
    icon: Painter,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilledTonalIconButton(
        onClick = onClick,
        modifier = modifier,
        shape = CircleShape,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
    ) {
        Icon(painter = icon, contentDescription = contentDescription)
    }
}

// Bad — rebuilt from primitives; no real 48dp touch target, no ripple/state layer,
// manual padding, no built-in accessibility role
@Composable
fun TintedIconButton(
    icon: Painter,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(painter = icon, contentDescription = contentDescription)
    }
}
```

---

## Slot Composables

Use `@Composable` lambda parameters for content areas that need to be flexible — primarily in design system components where the same container should accept different content:

```kotlin
// core/designsystem — component/ContentCard.kt (live code, signature): slots where the content varies in shape,
// typed parameters where only the value varies
@Composable
fun ContentCard(
    modifier: Modifier = Modifier,
    style: CardStyle = CardStyle.Elevated,
    media: (@Composable () -> Unit)? = null,     // slot: an image, a map, a chart…
    title: String? = null,                       // typed: always a line of text
    body: String? = null,
    actions: (@Composable () -> Unit)? = null,   // slot: any buttons
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    colors: ContentCardColors = ContentCardDefaults.colors(),
    // … contentPadding, shape, elevation: overrides that default to tokens
)
```

Feature-level composables should prefer typed parameters over slots. Slots add indirection — use them when the content truly varies in shape, not just in value.

---

## Component Decomposition & Visibility

Extract sub-composables when they represent a conceptually independent UI element that could be useful in a different context. Apply strict visibility rules:

| Visibility | When |
|---|---|
| `private` | Used only in the same file |
| `internal` | Scoped to the feature module |
| `public` | Only if it lives in `:core:designsystem` |

When in doubt, start `private` and promote visibility only when reuse actually happens.

---

## Modifier Extensions

Write modifier extensions as plain functions that chain existing modifiers. When a modifier needs its own state or animation, implement it with `Modifier.Node` (a `ModifierNodeElement` + `Modifier.Node`). Never make a modifier extension `@Composable`, and never use `composed {}`: both tie it to composition, and `composed` is discouraged by Compose because it allocates on every recomposition. The template has no `composed` anywhere.

```kotlin
// Good — plain extension chaining existing modifiers (core/designsystem — ChatBubble.kt, live code)
private fun Modifier.replyBar(color: Color): Modifier = drawBehind {
    val width = ReplyBarWidth.toPx()
    val x = if (layoutDirection == LayoutDirection.Ltr) 0f else size.width - width
    drawRect(color, Offset(x, 0f), Size(width, size.height))
}

// Good — a factory over existing modifiers
fun Modifier.roundedBackground(color: Color, shape: Shape = ShapeTokens.Medium) = background(color, shape)

// Bad — composed {} (or a @Composable modifier) for something a plain chain can do
fun Modifier.roundedBackground(color: Color) = composed { background(color, RoundedCornerShape(12.dp)) }
```

Colors passed to a modifier come from the theme at the call site (`MaterialTheme.colorScheme.…`), since the extension itself isn't composable.

---

## Previews — Every Distinct State, Always

Every component you build **must** ship with previews that show **every distinct state it can render**. This is not optional and not "preview the happy path." A state is *distinct* whenever the component looks different on screen. Enumerate them mechanically from the component's inputs and environment:

- **Each value of every `Boolean` / `enum` parameter that affects the UI**: `isSelected` true *and* false, `enabled` true *and* false, each `enum` variant. If two booleans both change the look, preview the meaningful combinations, not just one.
- **Each content/data variation**: empty, single item, many items; loading, error, success; short text *and* long text that wraps or truncates.
- **Each look the component takes on different widths**: when the layout can reflow, add `@Preview(widthDp = 320)` (compact) and `@Preview(widthDp = 840)` (expanded). When a large font scale could break the layout, add `@Preview(fontScale = 2f)`.
- **Dark theme** when the component draws its own colors in a way that could fail there (custom containers, scrims, tints, extended colors): a preview with `AppTheme(themeMode = ThemeMode.DARK, dynamicColor = false)`.

How the template writes them (all 97 previews in `core:designsystem` follow this):

- **Grouping:** all values of **one** enum may share one preview function, laid out in a `Column` / `Row` with `entries.forEach`, so the variants can be compared side by side (`CardStyle.entries.forEach { ContentCard(style = it, …) }`). Each other state (disabled, checked, long text, empty, a width or font scale) gets its own `@Preview` function. Don't use `PreviewParameter`.
- **Theme:** every preview is wrapped in `AppTheme(dynamicColor = false)`, so it shows the spec's colors and not the wallpaper colors of the machine that renders it. Dark previews use `themeMode = ThemeMode.DARK`, which exercises the same theme logic as the app (not `uiMode`, which only Android understands).
- **Names:** `private fun <Component><State>Preview()`, written as an expression body: `= AppTheme(dynamicColor = false) { … }`.
- **Sample data:** realistic, short literals. Previews are the one place where hardcoded text is fine (they aren't shipped UI).
- **Spacing:** use `Spacing` tokens for the padding around the sample (`Modifier.padding(Spacing.L)`).

Previews live in `commonMain`, next to the component, with `androidx.compose.ui.tooling.preview.Preview` (from `org.jetbrains.compose.ui:ui-tooling-preview`, which `cmp.library` adds to `commonMain`; `ui-tooling` is added to Android debug so Android Studio can render them). In the Compose Multiplatform version in the catalog, the common annotation has `name`, `group`, `widthDp`, `heightDp`, `locale`, `fontScale`, `showBackground`, `backgroundColor`, `showSystemUi`, `uiMode`, `device`, `apiLevel` and `wallpaper`. Android Studio renders them through the Android target; prefer the parameters that mean the same on both platforms (`widthDp`, `heightDp`, `fontScale`, `locale`) and drive the theme through `AppTheme`.

```kotlin
// core/designsystem — component/ContentCard.kt (live code)
@Preview
@Composable
private fun ContentCardStylesPreview() = AppTheme(dynamicColor = false) {
    // One preview for every value of one enum
    Column(Modifier.padding(Spacing.L), verticalArrangement = Arrangement.spacedBy(Spacing.L)) {
        CardStyle.entries.forEach { ContentCard(style = it, title = "Glacier hike", body = "6.4 km loop · 3 h. Early-bird price until Friday.") }
    }
}

@Preview
@Composable
private fun ContentCardDisabledPreview() = AppTheme(dynamicColor = false) {
    // Its own preview for another state
    ContentCard(modifier = Modifier.padding(Spacing.L), title = "Sold out", body = "Next date opens in May.", onClick = {}, enabled = false)
}
```

```kotlin
// Illustrative: the extra previews a feature component adds when they show something new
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

@Preview(name = "Font scale 2x", fontScale = 2f)
@Composable
private fun NoteItemLargeFontPreview() = AppTheme(dynamicColor = false) {
    NoteItem(title = "Meeting notes", formattedDate = "Mar 15, 2026", onNoteClick = {}, onDeleteClick = {})
}

@Preview(name = "Expanded width", widthDp = 840)
@Composable
private fun NoteItemWidePreview() = AppTheme(dynamicColor = false) {
    NoteItem(title = "Meeting notes", formattedDate = "Mar 15, 2026", onNoteClick = {}, onDeleteClick = {})
}
```

The only previews you skip are states the component cannot actually render: don't invent states just to add previews, and don't add a width, font-scale or dark preview that would look exactly like an existing one. But when in doubt, add the preview: an unwritten preview is the default failure here, not an over-written one.

Previews are not tests. Behaviour (clicks, semantics, state changes) is checked with `runComposeUiTest` in `commonTest` (`kmp-ui-testing`); `core:designsystem` has one UI test file per component group (`ButtonsUiTest`, `TextInputsUiTest`, …).

---

## String Resources

All user-facing text must come from string resources — never hardcode strings in composables. This enables localization and keeps text centralized.

```kotlin
// import org.jetbrains.compose.resources.stringResource
// import <module package>.generated.resources.Res
// import <module package>.generated.resources.note_title_label
Text(text = stringResource(Res.string.note_title_label))
```

There is no `R` class in shared code — always use Compose Multiplatform resources (`Res.string.*`, `Res.drawable.*`, `Res.plurals.*`) from `org.jetbrains.compose.components:components-resources`. For content descriptions, follow the same pattern — `stringResource(Res.string.cd_delete)`, not a raw string.

Resources are owned per module:

```
feature/notes/presentation/src/commonMain/composeResources/
├── values/strings.xml        ← default strings
├── values-de/strings.xml     ← localized strings
└── drawable/                 ← vector XML, png, jpg
```

- Each module gets its own generated, `internal` `Res` class (package `<module package>.generated.resources`) and can only read its own resources.
- Strings and drawables used by more than one feature live in `:core:presentation` / `:core:designsystem`, which expose them through public API: composables that read their own strings (`LoadingOverlay`'s "Loading"), the icon object (`AppIcons`), or `UiText` mappers (`DataError.toMessage()` uses `core:presentation`'s `error_*`). No module in the template sets `compose.resources { publicResClass = true }`; keep `Res` internal and expose what's needed through such API.
- Never put strings or drawables for shared UI into `androidMain/res`.

String names follow one pattern, so a key tells you where it's used:

| Kind | Pattern | Example |
| --- | --- | --- |
| Screen text | `<feature>_<screen>_<purpose>` | `articles_list_empty_title`, `articles_detail_back` |
| Text shared by a feature's screens | `<feature>_<purpose>` | `articles_source_and_date` |
| Validation message | `<feature>_validation_<field>_<rule>` | `auth_validation_username_too_short` (illustrative) |
| Feature error | `<feature>_error_<case>` | `articles_error_subscription` (illustrative) |
| Shared (in `core:presentation`/`core:designsystem`) | `common_<purpose>`, `error_<case>` | `common_character_counter`, `error_no_internet` |
| Content description | `cd_<purpose>` | `cd_loading`, `cd_clear_search` |

Messages that carry values use positional arguments (`%1$d`) and a `UiText.Resource(res, args)` (`kmp-presentation-mvi` §UiText), never string concatenation.

---

## Loading overlay

`:core:designsystem` provides one component for "wait for this command to finish":

```kotlin
// core/designsystem — component/LoadingOverlay.kt (live code, signature)
enum class LoadingMode { Blocking, Inline }

@Composable
fun LoadingOverlay(
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    mode: LoadingMode = LoadingMode.Blocking,
    message: String? = null,
    colors: LoadingOverlayColors = LoadingOverlayDefaults.colors(),   // scrim + indicator, default from the theme
    scrimOpacity: Float = DEFAULT_SCRIM_OPACITY,                      // 0.32
)
```

- `Blocking` fills its parent with a scrim (`colorScheme.scrim`), shows a centered `MorphLoader` (plus `message`, if given) and consumes touches. Use it while `isSubmitting` is true (`kmp-presentation-mvi` §Loading).
- `Inline` draws only the indicator, centered in its parent, for a region that is loading (a card, a list footer).
- It is drawn **inside** the screen's layout (a `Box` on top of the content), not as a platform `Dialog`. A dialog window can't be tested reliably with `runComposeUiTest` and steals accessibility focus.
- It announces `message`, or the design system's "Loading" (`cd_loading`), to screen readers via `clearAndSetSemantics { contentDescription = … }`, so the touch-swallowing layer isn't announced as a button.

---

## Animations

Ensure animated values are read inside `graphicsLayer {}` or `offset {}` lambdas so the animation runs in the draw/layout phase without triggering recomposition. Reading an animated value during composition means every frame causes a recomposition — wasteful and potentially janky.

```kotlin
// Good — animation reads deferred to graphicsLayer
val scale by animateFloatAsState(if (isSelected) 1.1f else 1f)
Box(
    modifier = Modifier.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
)

// Good — offset lambda defers position reads
val offsetY by animateDpAsState(if (isExpanded) 0.dp else (-16).dp)
Box(
    modifier = Modifier.offset { IntOffset(0, offsetY.roundToPx()) }
)

// Bad — reading animated value during composition
val alpha by animateFloatAsState(if (isVisible) 1f else 0f)
Box(modifier = Modifier.alpha(alpha))  // recomposes every frame
```

---

## Effect Handlers

Avoid `LaunchedEffect`, `SideEffect`, and `DisposableEffect` in components unless truly necessary. If a component needs to react to a value change, that reaction almost always belongs in the caller or the ViewModel — not inside the component itself.

The rare exceptions are Compose-internal concerns like requesting focus on first composition or cleaning up a callback registration.

---

## Accessibility

Use meaningful `contentDescription` on all interactive or informational visual elements — it is read by TalkBack on Android and VoiceOver on iOS. Always load descriptions from string resources. For purely decorative elements that convey no information, set `contentDescription = null`:

```kotlin
// Interactive — needs description
Icon(
    painter = AppIcons.Delete,
    contentDescription = stringResource(Res.string.cd_delete_note)
)

// Decorative — the text next to it already says it, so no description
Row {
    Icon(painter = AppIcons.CalendarToday, contentDescription = null)
    Text(text = formattedDate)
}
```

Interactive elements also need a touch target of at least 48dp (M3 components and the design system's buttons give it by default) and a semantics role when built from primitives (`Modifier.clickable(role = Role.Button)`, `toggleable`, `selectable`). Behaviour and semantics are asserted in UI tests (`kmp-ui-testing`).

---

## Checklist: Building a New Component

- [ ] Check `:core:designsystem` (and the spec, `docs/design-system/index.html`) for existing composables to reuse
- [ ] When building a design system component, base it on a Material 3 composable (choose the right variant — e.g. `FilledTonalIconButton` for an icon button with a background); raw `Box` / `Column` / `Row` only as a fallback
- [ ] Design system component: named by look or function (no `App` prefix, no M3 name), own `<Name>.kt` file, spec (`spec.js`) and Kotlin changed in the same commit, `./gradlew check` passes (`DesignSystemSpecParityTest`, `TokensParityTest`)
- [ ] Accept only needed parameters — not the entire screen state
- [ ] Actions bubble up via named lambdas (`onXClick`, `onXChange`)
- [ ] Include `modifier: Modifier = Modifier` parameter
- [ ] No local state unless purely Compose-internal
- [ ] Wrap clickable icons in `IconButton` with `contentDescription`
- [ ] Icons only from `AppIcons`; a missing icon is added there (no Material Icons artifact)
- [ ] Prefer relative sizing over hardcoded dimensions; padding, gaps, elevation and shapes from `Spacing`, `Elevation`, `ShapeTokens`
- [ ] Colors from `MaterialTheme.colorScheme` / `AppTheme.extendedColors`, not hardcoded
- [ ] All user-facing strings via `stringResource(Res.string.*)` from the module's `composeResources`, keys named by the pattern in §String Resources
- [ ] No Android-only APIs (`R`, `LocalContext`, `android.*`) in `commonMain`; platform needs go behind `expect`/`actual`
- [ ] Modifier extensions are plain functions or `Modifier.Node`, never `@Composable` or `composed {}`
- [ ] Animations read in `graphicsLayer {}` / `offset {}` lambdas
- [ ] Previews for every distinct state — every UI-affecting `Boolean`/`enum` value (one enum's values may share a preview via `entries.forEach`), content/data variation, short *and* long text, plus dark (`AppTheme(themeMode = ThemeMode.DARK, dynamicColor = false)`), width and `fontScale` previews where they show something new — all wrapped in `AppTheme(dynamicColor = false)`
- [ ] Set visibility: `private` / `internal` / `public` based on scope
- [ ] No effect handlers unless truly necessary
