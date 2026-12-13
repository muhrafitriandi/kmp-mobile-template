# Design system spec: the details

Reference for **kmp-compose-components** [Design System Components — Material 3 First](../SKILL.md#design-system-components--material-3-first). The binding rules are in the skill; this file holds the mechanics you need when you change `core:designsystem` or its spec.

## The spec is the API

`docs/design-system/` is the approved spec of `:core:designsystem` (open `index.html`; how it works: its `README.md`). It's an interactive playground: every component, parameter, enum entry, range and default in `docs/design-system/scripts/spec.js` exists in the Kotlin API with the same name, and nothing else does. If the playground offers sizes A, B and C, the component supports exactly A, B and C.

- **Kit and catalog.** Each component in `spec.js` has `"module": "kit"` (`core:designsystem`, package `…core.designsystem.component`) or `"module": "catalog"` (`core:designsystem-catalog`, package `…core.designsystem.catalog`; ADR 0014). The catalog holds the 14 optional business components and depends on the kit only; no feature depends on it by default. A catalog component moves to the kit when two features use it.
- **Parity test.** `DesignSystemSpecParityTest` (a host test in each of the two modules) reads `spec.js` and fails on any difference for that module's components: a missing public composable, a spec parameter or callback with no Kotlin parameter, an enum whose entries differ, a colors override that swaps its arguments. The kit's test also fails on a component without a `"module"`. The checks are `SpecParity` in `core:testing` (`androidMain`); both modules call them. It finds each component as the class `<module package>.<Name>Kt`, so each component lives in its own `<Name>.kt` file (`core/designsystem/.../component/` or `core/designsystem-catalog/.../catalog/`). `TokensParityTest` in each module does the same for its tokens, colors and typography.
- **`kotlinOnly`.** A parameter no playground control can express (a value range, a set of dates, an optional callback) goes in the component's `kotlinOnly` array in `spec.js`. It has no control and isn't in the snippet, but it is in the API table and the parity test checks it.
- **`previewOnly`.** The opposite: a control that only poses the preview (how far `SwipeRevealRow` is swiped) is marked `"previewOnly": true`. It is not part of the Kotlin API.
- **`kotlinName`.** A spec parameter whose Kotlin name differs (the `cornerRadius` control is `shape` in Kotlin) carries `"kotlinName"`.
- **The one exception.** Adaptive layouts (`Adaptive<Purpose>Layout`) live in the `layout/` package, not `component/`, and are not spec components, because the playground can't simulate a window size (**compose-adaptive-layouts**).
- **Internal building blocks.** Shared pieces (`ButtonCore.kt`, `IconButtonCore.kt`, `InputFieldCore.kt`, `ButtonTokens.kt`) are `internal` and not in the spec. The catalog uses only the kit's public API, so the few pieces it shares with the kit are public and documented: `StatusTone.colors` / `ToneColors`, `ComponentSize.avatarSize`, `Dp.fixedSp`, `DefaultBorderWidth`, and the step markers `StepState`, `stepState`, `StepState.label`, `StepCircle`, `MarkerRingWidth`.
- **Testable logic.** Put pure logic (scoring, masks, rounding) in an `internal` class or object and unit-test it (live: `PasswordStrengthTest`, `PhoneMaskTest`, `SelectionMathTest`). Tap handling that reads the pointer position (`pointerInput`) makes Kover measure the whole component file, so prefer `clickable` targets.

## API shape, in full

Every component mirrors Material 3:

- Required content and callbacks first (`text`, `icon`, `onClick`), then `modifier: Modifier = Modifier` as the first optional parameter. A component with no required parameter starts with `modifier` (`ContentCard`, `LoadingOverlay`).
- Then the optional content, state and look: `style` / `size` / `type` enums, optional icons or slots, `checked` / `selected`, `enabled`. Live order in `BoxButton`: `text, onClick, modifier, style, size, leadingIcon, trailingIcon, checked, enabled, colors, textStyle, contentPadding, iconSize, iconSpacing, shape, elevation, border`.
- Last, the overrides that default to tokens:
  - `colors = <Name>Defaults.colors(...)` from color roles, never raw colors
  - `textStyle` from the type scale
  - `contentPadding`, `shape`, `elevation`, `border = BorderStroke(...)`, `iconSize`
- Shared vocabularies are defined once:
  - `ComponentSize { ExtraSmall, Small, Medium, Large, ExtraLarge }` (`ButtonTokens.kt`) for buttons, icon buttons, avatars, the quantity stepper and slider tracks
  - `StatusTone { Neutral, Info, Success, Warning, Error, Brand }` (`StatusTone.kt`) for every status component
  - `IconButtonStyle { Standard, Filled, Tonal, Outlined }` (`ButtonTokens.kt`) for the icon buttons

## Beyond Material 3

Components outside the M3 catalog are welcome when apps need them (for example `Shimmer`, `Avatar`, `StatusTag`, `CurrencyField`, `QuantityStepper`, `SwipeRevealRow`, `ChatBubble`). The full, current list is the table in `docs/design-system/README.md` [Custom components](../../../../docs/design-system/README.md#custom-components). They follow every rule of the skill and are built from M3/Compose primitives; the spec marks them **Custom** and names their base.

## Typography and colors are generated

- `AppTypography` (`theme/Type.kt`) is generated from the typography playground (Foundations → Typography → Export to Kotlin: fonts, scale, weights, per-role overrides, Expressive emphasized styles).
- Success, warning and info roles are `AppTheme.extendedColors` (Color → Export to Kotlin), never hardcoded greens and ambers.
- `LightColors` / `DarkColors` (`theme/Color.kt`) come from the Color page's theme, generated either from a **seed** or from the **brand color**. Brand mode has Exact / Accessible / Tonal fidelity and an on-color choice, applied to the light and the dark scheme alike. Never hand-pick role colors: change the theme settings and export again, and keep the contrast report passing.
- `Color.kt` and `Type.kt` are never edited by hand; `TokensParityTest` fails when code and spec differ.

## Tokens (`theme/Tokens.kt`, `theme/ShapeTokens.kt`)

They mirror the spec's `tokens.css`.

| Token | Values | Use for |
| --- | --- | --- |
| `Spacing` | `None` (0), `Xxs` (2dp), `Xs` (4), `S` (8), `M` (12), `L` (16), `Xl` (24), `Xxl` (32), `Xxxl` (48) | padding, gaps, `Arrangement.spacedBy` |
| `Elevation` | `Level0` … `Level5` (0, 1, 3, 6, 8, 12dp) | tonal / shadow elevation |
| `ShapeTokens` | `None` (0), `ExtraSmall` (4dp), `Small` (8), `Medium` (12), `Large` (16), `LargeIncreased` (20), `ExtraLarge` (28), `ExtraLargeIncreased` (32), `ExtraExtraLarge` (48), `Full` (circle) | corners; `AppShapes` maps them into `MaterialTheme.shapes` |
| `StateOpacity` | `HOVER` (0.08), `FOCUS` (0.10), `PRESSED` (0.10), `DRAGGED` (0.16), `DISABLED_CONTENT` (0.38), `DISABLED_CONTAINER` (0.12) | custom state layers and disabled looks |

## Money

**Money is a `Long` of minor units, never a `Double`.** It's formatted only by the design system's `MoneyFormat` (`money/MoneyFormat.kt`, currency presets + overrides; `docs/design-system/README.md` [Money: CurrencyField and MoneyFormat](../../../../docs/design-system/README.md#money-currencyfield-and-moneyformat)). `CurrencyField`, `ReceiptSummary` and `StatCard` use it, and so does any screen that shows a price.

## Changing the design system

1. Change `docs/design-system/scripts/spec.js` (the parameter or enum entry, with its Kotlin type and default). If it changes the look, update the component's renderer in `scripts/components.js`. A new component gets a `spec.js` entry and a renderer registered under the same `id`.
2. Open `index.html` and check the control, the preview, the states and the snippet.
3. Change the Kotlin component (a new component gets `"module": "kit"` or `"catalog"` in `spec.js` and its file in that module) **in the same commit**, never one of them alone.
4. Run `./gradlew check`: it runs `DesignSystemSpecParityTest` and `TokensParityTest`.

Full steps: `docs/design-system/README.md` [Changing the design system](../../../../docs/design-system/README.md#changing-the-design-system).
