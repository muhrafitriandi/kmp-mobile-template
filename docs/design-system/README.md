# Design system spec

The spec for `core:designsystem` and `core:designsystem-catalog`, as an interactive playground: Material 3 Expressive tokens, configurable typography, and 59 components (29 from the M3 catalog, 30 custom ones marked **Custom**). Each component's `"module"` says where it lives: the 45 `kit` components in `core:designsystem`, the 14 optional `catalog` ones (`ReceiptSummary`, `CouponTicket`, `ChatBubble`, `CalendarStrip`, `StatCard`, `UsageBar`, `Timeline`, `Countdown`, `RatingBar`, `QuantityStepper`, `ColorSwatchPicker`, `FileAttachment`, `SwipeRevealRow`, `AvatarGroup`) in `core:designsystem-catalog` ([ADR 0014](../adr/0014-design-system-scope.md)). Each component has a live preview, one control per parameter, the matching Kotlin call, every interaction state and its API table.

**Open it:** double-click `index.html` (any modern browser, no build step). Fonts, icons and the seed-color generator come from Google Fonts and jsDelivr; offline, the page still works with the M3 baseline colors and fallback fonts.

## The rule: the playground is the API

What the playground offers is exactly what the Compose API offers, with the same names:

- Every component, parameter, enum entry, range and default in `scripts/spec.js` exists in its module (`core:designsystem` or `core:designsystem-catalog`, by its `"module"`) with the same name, and nothing else does.
- A parameter a playground control can't express (a value range, a set of dates, an optional callback) is listed in the component's `kotlinOnly` array: it has no control and isn't in the snippet, but it is in the API table and the parity test.
- The opposite, a control that only poses the preview (like how far SwipeRevealRow is swiped, which in the app comes from the drag), is marked `"previewOnly": true`: it has a control, but it isn't in the snippet, the API table or the Kotlin API.
- If `size` offers `ExtraSmall · Small · Medium · Large · ExtraLarge` here, `ComponentSize` has exactly those five entries, in that order.
- The Kotlin snippet under each preview is a real call: copy it into a screen and you get what the preview shows. It lists only the arguments that differ from the defaults.
- `DesignSystemSpecParityTest` in each of the two modules reads `spec.js` and fails when a Kotlin enum or component signature of that module differs from it, or when one of its spec components has no Kotlin counterpart. The kit's test also fails when a component has no `"module"`. The checks themselves are `SpecParity` in `core:testing`.

## Naming

Components are named after what they look like or do: `PillButton`, `BoxButton`, `CircleIconButton`, `InputField`, `BottomNavBar`, `MessageBar`. No project prefix (`App…`). No Material 3 names either (`Button`, `Card`, `Checkbox`), so a design-system component and its M3 base can be used in the same file. Shared vocabularies are defined once: `ComponentSize` serves buttons, icon buttons and slider tracks.

## API shape

Each component follows the M3 pattern:

- **Content and behaviour:** text, icons, `enabled`, `checked` / `selected`, callbacks.
- **Look:** `style` / `size` / `type` enums.
- **Overrides:** each defaults to its token value.
  - `colors = <Name>Defaults.colors(…)`, from theme color roles, so overrides follow light/dark and the seed.
  - `textStyle`, from the type scale.
  - `contentPadding`, `cornerRadius`, `elevation`, `border`, `iconSize`, and `Modifier.sizeIn` for minimum sizes.

Some overrides only show in a given configuration, e.g. a border color on the Outlined style. The playground says so under the control ("Visible style = Outlined").

## Theme: seed or brand color

The toolbar switches between **Seed** and **Brand** and edits the active color. **Foundations → Color** has every option (`theme` in `spec.js`):

| Parameter | What it does |
| --- | --- |
| `colorSource` | `Seed`: M3 derives every color from one seed (tonal spot). `Brand`: your brand color becomes the primary; M3 builds the rest around it (fidelity variant, which keeps the brand's saturation). |
| `seedColor` / `brandPrimary` | The source color. |
| `brandSecondary`, `brandTertiary` | Optional brand colors; empty means derived from the brand primary. |
| `brandFidelity` | See below. |
| `onBrandColor` | Text and icons on the primary: `Auto`, `White`, `Black`. |
| `contrastLevel` | `Standard`, `Medium` or `High` (M3 contrast levels). |

`brandFidelity` has three settings, and each **applies to the light and the dark scheme alike**. Both schemes are generated from the brand, and the toolbar's Light / Dark / System toggle works the same in Seed and Brand mode.
- **Exact:** the primary is the brand hex itself, in light and dark.
- **Accessible:** per scheme, the tone of the brand's hue nearest to the brand that reaches text contrast (4.5:1, 7:1 at High) in both of its jobs:
  - as a fill with text on it (primary / onPrimary)
  - as text and icons on that scheme's background (surface / primary)

  Light usually lands a little deeper, dark a little lighter; when the brand already passes, it stays exact.
- **Tonal:** standard M3, where the brand drives the palette (a deeper primary in light, a lighter one in dark).

For example, `#E84E15`:

| Fidelity | Light primary | Dark primary |
| --- | --- | --- |
| Exact | `#E84E15`. White text would be 3.80:1, so Auto picks black (5.53:1); as text on the light background it's 3.6:1, so large text and icons only | `#E84E15`, black text 5.53:1, 4.88:1 on the dark background |
| Accessible | `#D13E00`, white text 4.77:1, 4.55:1 on the background | `#E84E15` (already passes) |
| Tonal | `#A93100` | `#FFB59E` |

Darker brands need Accessible most in dark: blue `#0B57D0` is only 2.91:1 on its dark background, so Accessible lightens it to `#3E77F0`. M3 keeps containers, secondary, tertiary, neutrals and extended colors consistent in each scheme.

The page shows:
- **your brand next to the light and dark primaries**
- **the same components rendered in light and dark side by side**
- **a contrast report** for the key pairs in both schemes (including the primary as text on the background), marked against 4.5:1 (text) and 3:1 (large text / UI)

**Export to Kotlin** produces `Color.kt` (`LightColors` and `DarkColors`) for whichever mode is active, and its header records the settings.

## Typography

**Foundations → Typography** is a playground of its own. Its parameters are defined in `spec.js` under `typography`.

| Parameter | What it does |
| --- | --- |
| `brandFont` | The display, headline and title roles. Ten Google Fonts families, loaded on demand. |
| `plainFont` | The body and label roles. |
| `scale` | Multiplies every size. |
| `lineHeightScale` | Multiplies every line height. |
| `trackingOffset` | Added to every role's letter spacing. |
| `regularWeight`, `mediumWeight` | The weights used by the M3 roles. |
| `emphasizedWeightOffset` | Extra weight of the Expressive emphasized styles. |
| Role overrides | Size, line height, weight and tracking of any one role. |

Every component reads the type roles, so a change restyles every page, not just the specimen. The sample screen shows it in context. **Export to Kotlin** produces `Type.kt` (font families + `AppTypography`, including the emphasized styles), the type counterpart of the color export. Settings are remembered in your browser.

## Extended colors

M3 has no success, warning or info roles; status components need them. `theme.js` adds `success`, `warning` and `info`, each with `on…`, `…Container` and `on…Container`. Each is a fixed hue harmonized toward the seed, at the M3 custom-color tones. They appear on the Color page and in every color picker. In Kotlin they're `AppTheme.extendedColors.success` and so on, and the Color export includes `ExtendedColors`.

## Custom components

Components outside the M3 catalog are welcome when an app needs them. They follow the same rules as the M3 ones: a name that describes look or function, every relevant parameter in the spec, tokens only, the same override pattern, controls and states. Each is built from M3 or Compose primitives, named in its "base" line.

| Group | Components |
| --- | --- |
| Loading | `Shimmer` (block, circle or text lines; direction, angle, speed, pause, band width, colors), `ShimmerTemplate` (list, card, profile or article skeleton in one call) |
| Containment | `CornerBadge` (triangle or ribbon in any corner), `EmptyState`, `SectionHeader`, `ExpandableSection`, `SwipeRevealRow`, `Timeline`, `CouponTicket`, `ReceiptSummary` |
| Identity | `Avatar` (initials, image or icon; presence status), `AvatarGroup` (overlap, +N overflow) |
| Communication | `StatusTag` (6 tones × 3 styles), `InlineBanner`, `StatCard`, `UsageBar`, `Countdown`, `FileAttachment`, `ChatBubble` |
| Text inputs | `CurrencyField`, `PhoneField`, `PasswordStrengthMeter`, `CodeInput`, `SearchField` |
| Selection and buttons | `QuantityStepper`, `RatingBar` (half steps), `StepIndicator`, `CalendarStrip`, `ColorSwatchPicker` |

Some previews are **live**: type in `CurrencyField` or `PhoneField` and the text reformats as it would on a phone, while the parameter controls and the Kotlin snippet follow. These are *behaviours* in `components.js` (`BEHAVIORS`): a small binder per component that the playground attaches to the preview.

## Money: CurrencyField and MoneyFormat

Money is never a `Double`. Amounts are `Long` **minor units** (cents, sen; for 0-decimal currencies, whole units) of the field's effective `fractionDigits`. One shared, pure formatter, `MoneyFormat`, turns them into text, so `CurrencyField`, `ReceiptSummary` and `StatCard` show money the same way.

- **Currencies** are presets in `spec.js` (`currencies`), each with symbol, fraction digits, grouping and decimal separators, grouping style (Indian 1,23,45,678 for INR), symbol position and spacing. The 16 presets are IDR, USD, EUR, JPY, GBP, SGD, MYR, CNY, INR, KRW, AUD, CHF, BRL, THB, VND and BHD (3 decimals).
- **Every preset value can be overridden per field:**
  - `display` (Symbol / Code / None)
  - `symbolPosition`, `symbolSpacing`
  - `fractionDigits`
  - `groupingSeparator`, `decimalSeparator`
  - `grouping`
  - `negativeStyle` (−1 or (1))
- **Input:**
  - **Natural:** the person types the amount, and the decimal separator starts the decimals.
  - **Cents:** digits shift in from the right, like a card terminal.
  - `allowNegative` controls the minus sign.
  - `maxAmount` turns the field to error.
  - Equal decimal and grouping separators are rejected with a message.
- The formatter rules are pinned by tests on outputs like `Rp 1.250.000`, `$1,234.56`, `1.234,56 €`, `¥1,235`, `₹1,23,456.78`, `BD 1.250`, `($1,234.56)` and both input modes. `MoneyFormat` in Kotlin must produce the same strings.

`CornerBadge` follows the common corner-badge pattern: a filled triangle or a diagonal ribbon clipped by its host, with the text rotated along the corner's diagonal. The Medium article it was requested from couldn't be fetched (the site refuses automated access), so its exact API wasn't copied.

## Files

| File | What it holds |
| --- | --- |
| `scripts/spec.js` | **The contract.** Pure JSON after the one assignment. Components, parameters (kind, Kotlin type, default, range, options), enums, icons, and each component's token tables (sizes, style colors). This is the file to review. |
| `scripts/components.js` | One renderer per component: parameter values → HTML. Pure functions, built only from tokens. |
| `scripts/playground.js` | Builds navigation, controls, preview, Kotlin call, states and API table from the spec. No per-component code. |
| `scripts/theme.js` | Seed color + light/dark → every M3 color role plus the extended roles; Kotlin export of `LightColors` / `DarkColors` / `ExtendedColors`. |
| `scripts/typography.js` | Type configuration → every type role (and emphasized variant); font loading; Kotlin export of `Type.kt`. |
| `styles/tokens.css` | Type scale, shape scale, elevation, state-layer opacities, spacing, motion. |
| `styles/components.css` | Component structure and state layers. |
| `styles/playground.css` | The page around the components. |

## Changing the design system

1. Change `scripts/spec.js`: add the parameter or enum entry, with its Kotlin type and default.
2. If it changes how the component looks, handle it in the component's renderer in `scripts/components.js`. A parameter that changes nothing visible or behavioural doesn't belong in the spec.
3. Open the page and check the control, the preview, the states and the snippet.
4. Change the Kotlin component in the same commit. The parity test (`DesignSystemSpecParityTest`) fails until both match.

Adding a component: add its entry to `spec.js` (`id`, `name`, `group`, `m3`, `description`, `callbacks`, `states`, `groups`, `tokens`, `params`) and register a renderer under the same `id` in `components.js`.

Color: pick a seed in the toolbar, then **Color → Export to Kotlin** produces the `Color.kt` for `core:designsystem`.