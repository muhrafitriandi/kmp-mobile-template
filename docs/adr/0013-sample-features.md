# 0013. Sample features: references in the app, removable in one step

- Status: Proposed (the owner decided the direction on 2026-12-09)
- Date: 2026-12-09

## Context and problem statement

The owner decided that `articles` and `settings` stay in the app as working examples, and that two samples are added: `registration` (validation, Phase 29) and `backgroundtasks` (background work, Phase 34). A template with samples must still give a new app a clean start. Today it can't: the app shell needs `settings` to pick the theme (review F-3), and the E2E tests and baseline-profile journeys run on `articles`.

## Decision

1. **Rules for every sample:**
   - It is a normal feature (`domain`, `data`, `presentation`, `testing`) under exactly the same rules as any feature.
   - It uses only the foundation, and shows one pattern end to end, with full tests.
   - Nothing in `core` or the app shell may need it. Anything reusable a sample needs goes into `core` first, with its own tests.
2. **How they are reached:**
   - `articles` is the start route.
   - Its top bar has an overflow menu (`PopupMenu`) with Settings, Form validation and Background tasks. Each navigates through a `core:navigation` route, as cross-feature navigation already does.
3. **The theme seam (fixes F-3):**
   - `core:presentation` gets `interface AppearanceSource { val appearance: StateFlow<Appearance> }`, with `Appearance(themeMode, dynamicColor)`.
   - A default binding follows the system.
   - `settings` overrides the binding with the stored preference.
   - The shell reads only the interface, and renders at once with the default, never with `?: return`.
4. **`scripts/remove-samples.sh`** (Phase 30, also offered by `rename-template.sh`) removes:
   - the four sample features' modules, routes, entries, deep-link parsers, menu items, strings and tests;
   - their entities, DAOs and migrations in `core:database` (ADR 0015).

   It then switches the start route to an empty-shell placeholder in `:composeApp`.
5. **Test coverage after removal:**
   - the shell's own E2E checks (navigation, process death, deep links) run on a small fake feature in `core:testing` fixtures, not on `articles`;
   - the baseline-profile journey covers the start route and the first screen, whatever it is;
   - CI runs `remove-samples.sh` on a renamed copy and then `check` (Phase 30), which proves nothing depends on a sample.

## Consequences

- Good: the patterns are visible and runnable in the app. A new app still starts clean in one command.
- Good: the theme seam removes the shell's only dependency on a feature.
- Bad: the template ships more code. Every sample is held to the full test and review rules, and the removal script is checked in CI, so it can't rot.
