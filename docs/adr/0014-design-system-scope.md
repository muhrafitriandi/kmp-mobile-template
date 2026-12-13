# 0014. Design-system scope: a foundation kit, and a compiled optional catalog

- Status: Accepted (by the owner, 2026-12-09)
- Date: 2026-12-09

## Context and problem statement

`core:designsystem` has 59 components, built from `docs/design-system/` (`scripts/spec.js` is the API contract, checked by `DesignSystemSpecParityTest`). 14 of them (2 900 lines) are business-specific, and no screen uses them (review D-1):

`ReceiptSummary`, `CouponTicket`, `ChatBubble`, `CalendarStrip`, `StatCard`, `UsageBar`, `Timeline`, `Countdown`, `RatingBar`, `QuantityStepper`, `ColorSwatchPicker`, `FileAttachment`, `SwipeRevealRow`, `AvatarGroup`.

Every app built from the template compiles, tests and maintains them.

## Considered options

| Option | Problem |
| --- | --- |
| Keep all 59 in `core:designsystem` | Every app carries 2 900 lines it probably doesn't use, and their tests run on every build |
| Move the 14 to `docs/design-system` as Kotlin text that apps copy in (the roadmap's first idea) | Uncompiled code rots: the next Compose or token change breaks it silently, and nobody finds out until an app copies it |
| **Move the 14 to a separate, compiled module, `core:designsystem-catalog`** | Chosen |

## Decision

1. **Foundation kit (stays in `core:designsystem`):**
   - inputs: `InputField`, `PasswordField`, `PhoneField`, `CurrencyField`, `CodeInput`, `SearchField`, `PasswordStrengthMeter`;
   - selection: `LabeledCheckbox`, `LabeledRadioButton`, `LabeledSwitch`, `SegmentedControl`, `Chip`, `ValueSlider`, `RangeValueSlider`;
   - buttons: `PillButton`, `BoxButton`, `CircleIconButton`, `SquareIconButton`, `FloatingButton`;
   - feedback: `MessageBar`, `InlineBanner`, `EmptyState`, `LoadingOverlay`, `ProgressBar`, `ProgressRing`, `MorphLoader`, `Shimmer`, `ShimmerTemplate`, `PullToRefresh`, `StatusTag`, `CountBadge`, `CornerBadge`;
   - layout and containers: `ListRow`, `LabeledRow`, `ContentCard`, `SectionHeader`, `Separator`, `ExpandableSection`, `BottomSheet`, `ConfirmDialog`, `PopupMenu`, `StepIndicator`, `Avatar`;
   - navigation: `TopBar`, `BottomNavBar`, `TabBar`.

   It also keeps the shared internals (`ButtonCore`, `IconButtonCore`, `InputFieldCore`, tokens).
2. **Catalog (`core:designsystem-catalog`):**
   - It holds the 14 components above. It depends on `core:designsystem` only.
   - It stays compiled, previewed and tested in `check`.
   - **No feature depends on it by default.** An app adds the dependency when it needs one, or deletes the module.
3. The spec marks each component as `kit` or `catalog`. The parity tests check each module against its part of the spec.
4. A component moves from the catalog to the kit when two features use it, by the same rule that moves code into `core`.

The move is done in Phase 30.

**Implementation note (Phase 30, KMP-3002).** The catalog uses only the kit's public API. The few kit pieces it shares were `internal` and are now public, each with KDoc: `StatusTone.colors` / `ToneColors`, `ComponentSize.avatarSize`, `Dp.fixedSp`, `DefaultBorderWidth`, and the step markers (`StepState`, `stepState`, `StepState.label`, `StepCircle`, `MarkerRingWidth`) that `StepIndicator` and `Timeline` share. Copying them into the catalog would let the two drift from the spec's tokens. The parity checks moved to `SpecParity` in `core:testing` so both modules run the same ones on their part of the spec.

## Consequences

- Good: the kit is what every app needs. The catalog can't rot, because it is still compiled and tested.
- Good: deleting the catalog is deleting one module.
- Bad: one more module in the graph. It is the price of keeping the optional components honest.
