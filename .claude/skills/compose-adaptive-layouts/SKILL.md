---
name: compose-adaptive-layouts
description: |
  Adaptive Compose Multiplatform layouts for this KMP (Android + iOS) project - screens whose composable tree changes per window size: DeviceConfiguration and currentDeviceConfiguration() in core:designsystem, exhaustive when(configuration) branching, slot-based Adaptive<Purpose>Layout composables in core:designsystem, keeping state across a layout switch, insets and the safe area, and list + detail. Use it when elements are rearranged, appear or disappear, or change their container per device. Do NOT use it for sizing that fillMaxWidth, widthIn, weight or padding can solve. Trigger on "adaptive layout", "tablet layout", "iPad layout", "landscape layout", "window size class", "DeviceConfiguration", "isWideScreen", "two-pane", "list-detail", "side-by-side on tablet", or "different layout per screen size".
---

# Compose Adaptive Layouts

Everything here is `commonMain` Compose Multiplatform code that runs on Android (phones, tablets, foldables, resizable windows) and iOS (iPhone, iPad, iPad split view and Stage Manager windows). This project has no desktop or web target; `DESKTOP` below is a window-size category, not a platform.

> For screen structure (state ownership, side effects, recomposition), see **kmp-compose-architecture**; for building components, tokens and previews, **kmp-compose-components**; for forms, **kmp-form-validation**; for routes and two-pane navigation, **kmp-navigation**; for module rules, **kmp-module-structure**; for UI tests, **kmp-ui-testing**.

Rules carry a level, so you know which ones are negotiable:

| Tag | Meaning |
|---|---|
| **[Compose]** | General Compose practice: true in any Compose codebase |
| **[KMP]** | What changes because the code must run on Android **and** iOS |
| **[Project]** | A mandatory rule of this project |

How to read its examples:
- **`(live code)`** marks code in `core:designsystem` (`DeviceConfiguration`, `currentDeviceConfiguration()`, `DeviceConfigurationTest`), which every project keeps. In code, `<base package>` stands for your project's root package.
- This project ships **no adaptive layout yet**. `AdaptiveFormLayout`, `AdaptiveResultLayout`, `LoginScreen`, `SettingsScreen` and their strings are **illustrative**: they show the shape the first real layout must have.

Versions in use when this skill was last checked: Compose Multiplatform 1.12.2, JetBrains Material 3 adaptive 1.3.0, JetBrains window-core 1.5.1. Your project's `gradle/libs.versions.toml` is authoritative; never trust a version number from this text.

| API | Artifact (`commonMain`) | Added by |
| --- | --- | --- |
| `DeviceConfiguration`, `currentDeviceConfiguration()` | `core:designsystem` (`layout/`) | `cmp.feature` |
| `currentWindowAdaptiveInfoV2()` | `org.jetbrains.compose.material3.adaptive:adaptive` (`libs.compose.material3.adaptive`) | `api` of `core:designsystem` |
| `WindowSizeClass` and its `*_LOWER_BOUND` constants | `org.jetbrains.androidx.window:window-core` (`libs.jetbrains.window.core`) | `api` of `core:designsystem` |
| `Spacing`, `ShapeTokens`, `AppTheme`, components | `core:designsystem` | `cmp.feature` |

**[KMP]** Never put the Android-only `androidx.compose.material3.adaptive:*` or `androidx.window:window-core` coordinates in `commonMain`: the iOS build breaks. The imports stay `androidx.compose.material3.adaptive.*` / `androidx.window.core.layout.*`; only the Maven coordinates are JetBrains'.

---

## Principles

- **[Compose] Modifiers first.** `fillMaxWidth`, `widthIn`, `weight` and padding handle sizing; an adaptive layout is only for a composable tree that changes per device ([Scope](#scope-when-this-skill-applies)).
- **[Project] Branch on `DeviceConfiguration`** with an exhaustive `when` and no `else`, never on raw widths ([DeviceConfiguration](#deviceconfiguration-live-code), [Layout shape](#layout-shape)).
- **[Project] A shared structure is a slot-based `Adaptive<Purpose>Layout`** in `core:designsystem`, built after checking which screens share it ([Placement and naming](#placement-and-naming)).
- **[Compose] State survives a layout switch:** what must outlive it lives above the `when` or in the ViewModel ([Layout shape](#layout-shape)).

---

## Scope: when this skill applies

This skill applies **only** when the composable tree is structurally different across window sizes. It does **not** apply when the same hierarchy works everywhere with different widths, spacing or padding.

**At least one of these must be true:**

1. **Elements rearranged**: the layout direction changes (vertical stack → horizontal row, or the reverse).
2. **Elements appear or disappear**: a component exists in one configuration but not another (a side panel only on wide screens, the logo hidden on a phone on its side).
3. **The container changes**: the same content lives in a different container (full-bleed surface on a phone → centered card on a tablet).

**If none is true, don't create an adaptive layout.** Use responsive modifiers in the screen:

```kotlin
// Illustrative — ✗ does NOT need an adaptive layout: same hierarchy, just a capped width
private val ContentMaxWidth = 600.dp

@Composable
internal fun SettingsScreen(state: SettingsUiState, onEvent: (SettingsUiEvent) -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = ContentMaxWidth)   // capped on wide windows, centered by the Box
                .fillMaxWidth()
                .padding(horizontal = Spacing.L),
        ) {
            SettingsHeader(state.userName)
            SettingsList(state.items, onEvent)
        }
    }
}
```

```kotlin
// Illustrative — ✓ DOES need an adaptive layout: the structure changes
//   phone portrait:  logo above, form in a full-width sheet
//   phone landscape: logo + header left, form right (Row)
//   tablet/desktop:  logo above a centered card with a max width
@Composable
internal fun LoginScreen(state: LoginUiState, onEvent: (LoginUiEvent) -> Unit) {
    AdaptiveFormLayout(
        header = { LoginHeader() },
        logo = { LoginLogo() },
    ) {
        LoginForm(state, onEvent)
    }
}
```

**[Compose]** Other responsive tools that are *not* this skill: `Modifier.weight`, `widthIn(max = …)`, `LazyVerticalGrid(GridCells.Adaptive(minSize))` (more columns on wider screens, same item), `FlowRow`, and `BoxWithConstraints` for a component that adapts to the space **it** gets (not to the window).

---

## `DeviceConfiguration` (live code)

Every adaptive layout branches on one enum that classifies the current window:

```kotlin
// core/designsystem — layout/DeviceConfiguration.kt (live code)
@Composable
fun currentDeviceConfiguration(): DeviceConfiguration = DeviceConfiguration.fromWindowSizeClass(currentWindowAdaptiveInfoV2().windowSizeClass)

/** The window category an adaptive layout branches on (compose-adaptive-layouts). */
enum class DeviceConfiguration {
    MOBILE_PORTRAIT,
    MOBILE_LANDSCAPE,
    TABLET_PORTRAIT,
    TABLET_LANDSCAPE,
    DESKTOP,
    ;

    val isMobile: Boolean get() = this == MOBILE_PORTRAIT || this == MOBILE_LANDSCAPE

    val isWideScreen: Boolean get() = this == TABLET_LANDSCAPE || this == DESKTOP

    companion object {
        /** Checked in this order; the first match wins. A short window is always a phone on its side, whatever its width. */
        fun fromWindowSizeClass(windowSizeClass: WindowSizeClass): DeviceConfiguration = with(windowSizeClass) {
            when {
                minHeightDp < HEIGHT_DP_MEDIUM_LOWER_BOUND -> MOBILE_LANDSCAPE
                minWidthDp < WIDTH_DP_MEDIUM_LOWER_BOUND -> MOBILE_PORTRAIT
                minWidthDp < WIDTH_DP_EXPANDED_LOWER_BOUND -> TABLET_PORTRAIT
                minHeightDp < HEIGHT_DP_EXPANDED_LOWER_BOUND -> TABLET_LANDSCAPE
                else -> DESKTOP
            }
        }
    }
}
```

The bounds are the Material ones: width medium 600dp, width expanded 840dp, height medium 480dp, height expanded 900dp. The order matters: an earlier version checked width first and classified a phone on its side narrower than 840dp (800×360) as `DESKTOP`. `DeviceConfigurationTest` (live, `core:designsystem` `commonTest`) pins real sizes and every boundary:

| Window (width × height dp) | Example | Configuration |
| --- | --- | --- |
| 411 × 891 | phone | `MOBILE_PORTRAIT` |
| 891 × 411, 800 × 360 | phone on its side (any width; height < 480) | `MOBILE_LANDSCAPE` |
| 673 × 841, 800 × 1280 | unfolded foldable, tablet (iPad portrait is similar: width 600–839) | `TABLET_PORTRAIT` |
| 1280 × 800 | tablet on its side (iPad landscape is similar: width ≥ 840, height 480–899) | `TABLET_LANDSCAPE` |
| 1440 × 1024 | large window (a large iPad in landscape, a desktop-class Android window) | `DESKTOP` |
| 599 × 480 / 600 × 480 / 840 × 480 / 840 × 479 / 840 × 900 | boundaries: each bound belongs to the larger class | `MOBILE_PORTRAIT` / `TABLET_PORTRAIT` / `TABLET_LANDSCAPE` / `MOBILE_LANDSCAPE` / `DESKTOP` |

- **[KMP]** It classifies the **window**, not the device: an iPad in split view or a resizable Android window can be `MOBILE_PORTRAIT`, and it changes live when the window is resized, folded or rotated. Never read the screen or device size from a platform API.
- **[Project]** Change the mapping only in `DeviceConfiguration.kt`, and update `DeviceConfigurationTest` in the same change.
- **[Project]** Branch on it only in an adaptive layout or, for a one-line show/hide, in a Screen. Never in a ViewModel or a UiState: window size is a UI concern, and a ViewModel can't read it on iOS without composition.
- **[Compose]** Use the helpers for single decisions: `configuration.isMobile` (phone-sized in either orientation), `configuration.isWideScreen` (room for side-by-side content). Use the full `when` when several configurations get different trees.

---

## Before creating one: cross-screen pattern analysis

**[Project]** Before writing a new adaptive layout, look for an existing one:

```
Glob   core/designsystem/src/commonMain/kotlin/**/designsystem/layout/*.kt
Grep   currentDeviceConfiguration   (every module: layouts and one-off Screen branches)
```

Compare each result with what you need:

| Pattern element | What to compare |
|----------------|----------------|
| **Container** | Full-bleed surface vs centered card vs split pane |
| **Rearrangement** | Vertical-to-horizontal vs stacked-to-side-by-side |
| **Slots** | Header + content vs side panel + main vs form + actions |
| **Variant grouping** | Which `DeviceConfiguration` values share a branch |

**Decision:**
- An existing layout matches → **reuse it**.
- It's close but needs one more slot → **extend it** with an optional slot (`(@Composable () -> Unit)? = null`), without changing existing callers.
- Nothing matches → **create a new layout**.

When Figma mockups are provided, compare the variant structure across **all screens of the project**, not just the current one. If three screens use "full-bleed on phones, centered card on tablets", build one shared layout.

---

## Placement and naming

**[Project]** Adaptive layouts live in `core:designsystem`, in their own package next to `component`, `theme`, `icon` and `money`:

```
core/designsystem/src/commonMain/kotlin/<base package>/core/designsystem/layout/Adaptive<Purpose>Layout.kt
package <base package>.core.designsystem.layout
```

- **[Project]** One-off layouts (unique to one screen) go there too: a structure worth branching on is worth previewing per configuration in one place.
- **[Project]** `DeviceConfiguration` lives in the same `layout` package, so a layout needs no other module. It is a window category, not screen state: `core:designsystem` never depends on `core:presentation` or `core:navigation` (`checkModuleDependencies`, `kmp-module-structure`).
- **[Project]** Adaptive layouts are **not** design-system spec components: they are not in `docs/design-system/scripts/spec.js`, not in `DesignSystemSpecParityTest`'s `IMPLEMENTED` list, and not in the `component` package. The playground can't simulate a window size, and the parity test looks components up as `component.<Name>Kt`. They are checked by previews and UI tests per configuration instead ([Previews and tests](#previews-and-tests)). The visual pieces *inside* a layout (buttons, fields, cards) are spec components as usual.
- **[Project]** Name: `Adaptive<Purpose>Layout`, no project prefix (`kmp-compose-components` naming rule: names describe look or function, never `App…`).

| Purpose | Name |
|---------|-------------|
| Form (sign in, register, input) | `AdaptiveFormLayout` |
| Result (success, confirmation) | `AdaptiveResultLayout` |
| Detail (item detail, profile) | `AdaptiveDetailLayout` |
| Split within one route (filters + results, settings categories + page) | `AdaptiveSplitLayout` |

---

## Layout shape

```kotlin
// Illustrative — the shape every adaptive layout has
@Composable
fun Adaptive<Purpose>Layout(
    // other required slots first (header: @Composable ColumnScope.() -> Unit, …)
    modifier: Modifier = Modifier,
    configuration: DeviceConfiguration = currentDeviceConfiguration(),
    // optional slots: (@Composable () -> Unit)? = null
    content: @Composable ColumnScope.() -> Unit,          // main slot last, as a trailing lambda (live: BottomSheet, PullToRefresh); scope per rule 4
) {
    when (configuration) {
        DeviceConfiguration.MOBILE_PORTRAIT -> { /* vertical, full-bleed */ }
        DeviceConfiguration.MOBILE_LANDSCAPE -> { /* horizontal split or compact */ }
        DeviceConfiguration.TABLET_PORTRAIT -> { /* centered card or split */ }
        DeviceConfiguration.TABLET_LANDSCAPE -> { /* wide, side by side */ }
        DeviceConfiguration.DESKTOP -> { /* max-width constrained, centered */ }
    }
}
```

Rules:

1. **[Project] `configuration` is a parameter** defaulting to `currentDeviceConfiguration()`. Screens never pass it; previews and UI tests do, so every branch can be rendered on any device ([Previews and tests](#previews-and-tests)).
2. **[Project] The `when` is exhaustive, with no `else`**, so a new `DeviceConfiguration` entry fails the build everywhere it matters. Group configurations that share a structure:

   ```kotlin
   // ✓ Good — configurations with the same structure share a branch
   when (configuration) {
       DeviceConfiguration.MOBILE_PORTRAIT -> { /* full-bleed sheet */ }
       DeviceConfiguration.MOBILE_LANDSCAPE -> { /* Row: side content + form */ }
       DeviceConfiguration.TABLET_PORTRAIT,
       DeviceConfiguration.TABLET_LANDSCAPE,
       DeviceConfiguration.DESKTOP -> { /* centered card */ }
   }
   ```

3. **[Project] Each branch composes a different tree.** If the branches differ only in padding or width, it's not an adaptive layout:

   ```kotlin
   // ✗ Bad — only the padding differs: use a responsive modifier in the screen instead
   when (configuration) {
       DeviceConfiguration.MOBILE_PORTRAIT, DeviceConfiguration.MOBILE_LANDSCAPE ->
           Column(modifier.padding(Spacing.L)) { content() }
       DeviceConfiguration.TABLET_PORTRAIT, DeviceConfiguration.TABLET_LANDSCAPE, DeviceConfiguration.DESKTOP ->
           Column(modifier.padding(Spacing.Xxl)) { content() }
   }
   ```

4. **[Compose] The slot scope matches what every branch does with the content:**
   - `ColumnScope.() -> Unit` when the content is always laid out vertically
   - `RowScope.() -> Unit` when it is always laid out horizontally
   - `BoxScope.() -> Unit` when it is stacked or overlaid
   - `@Composable () -> Unit` when branches use different directions

5. **[Compose] `modifier` goes on the root of every branch**, exactly once, so callers' padding, insets and test tags apply whatever branch is shown.
6. **[Project] Layouts own no screen state.** They are structural containers: data and events come from the Screen, which gets them from the ViewModel (**kmp-compose-architecture** [State ownership](../kmp-compose-architecture/SKILL.md#state-ownership)). The only state a layout may hold is a Compose-owned holder for its own structure (a `ScrollState`), see rule 7.
7. **[Compose] Keep state across a switch.** Rotation, folding or resizing a window swaps the branch, and everything `remember`ed **inside** the old branch is disposed. Screen state is safe (it's in the ViewModel); a scroll position is not. Create holders that must survive the switch **above** the `when` and pass them into each branch (`val scrollState = rememberScrollState()` in the example below). On Android a rotation also recreates the activity; the ViewModel and `rememberSaveable` survive it, plain `remember` doesn't.
8. **[Project] Tokens, not numbers:** `Spacing.*`, `ShapeTokens.*`, `MaterialTheme.colorScheme.*`. A size with no token (a max width) is a named `private val` in the layout file.

### Full example: `AdaptiveFormLayout` (illustrative)

```kotlin
package <base package>.core.designsystem.layout

/** A form's maximum width on tablets and larger windows. */
private val FormMaxWidth = 480.dp

/** A sheet with only its top corners rounded, for the phone-portrait form. */
private val TopSheetShape = ShapeTokens.LargeIncreased.copy(bottomStart = ZeroCornerSize, bottomEnd = ZeroCornerSize)

/**
 * A sign-in or registration form: full-width sheet on phones, logo beside the form on a phone on its side,
 * a centered card on tablets and larger windows.
 */
@Composable
fun AdaptiveFormLayout(
    header: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    configuration: DeviceConfiguration = currentDeviceConfiguration(),
    logo: (@Composable () -> Unit)? = null,
    form: @Composable ColumnScope.() -> Unit,
) {
    val scrollState = rememberScrollState()          // survives a branch switch (rule 7)
    val colors = MaterialTheme.colorScheme

    when (configuration) {
        DeviceConfiguration.MOBILE_PORTRAIT -> Column(
            modifier = modifier.fillMaxSize().background(colors.background),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (logo != null) {
                Box(Modifier.padding(vertical = Spacing.Xxl)) { logo() }
            }
            Surface(
                color = colors.surface,
                shape = TopSheetShape,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.verticalScroll(scrollState).padding(Spacing.L),
                    verticalArrangement = Arrangement.spacedBy(Spacing.L),
                ) {
                    header()
                    form()
                }
            }
        }

        DeviceConfiguration.MOBILE_LANDSCAPE -> Row(
            modifier = modifier.fillMaxSize().background(colors.background).padding(Spacing.L),
            horizontalArrangement = Arrangement.spacedBy(Spacing.L),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.Xl)) {
                logo?.invoke()
                header()
            }
            Surface(color = colors.surface, shape = ShapeTokens.LargeIncreased, modifier = Modifier.weight(1f)) {
                Column(
                    modifier = Modifier.verticalScroll(scrollState).padding(Spacing.L),
                    verticalArrangement = Arrangement.spacedBy(Spacing.L),
                ) {
                    form()
                }
            }
        }

        DeviceConfiguration.TABLET_PORTRAIT,
        DeviceConfiguration.TABLET_LANDSCAPE,
        DeviceConfiguration.DESKTOP,
        -> Column(
            modifier = modifier
                .fillMaxSize()
                .background(colors.background)
                .verticalScroll(scrollState)
                .padding(vertical = Spacing.Xxl, horizontal = Spacing.L),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.Xxl),
        ) {
            logo?.invoke()
            Surface(
                color = colors.surface,
                shape = ShapeTokens.ExtraLargeIncreased,
                modifier = Modifier.widthIn(max = FormMaxWidth).fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = Spacing.Xl, vertical = Spacing.Xxl),
                    verticalArrangement = Arrangement.spacedBy(Spacing.L),
                ) {
                    header()
                    form()
                }
            }
        }
    }
}
```

- `Surface` (not `Modifier.background`) for the sheet and the card: it also sets the content color (`onSurface`) for the text inside.
- Phone on its side has no vertical room: the logo moves beside the form, and only the form scrolls.

The screen that uses it, following **kmp-form-validation** (`FormState`, one `FieldChanged` event) and the design-system fields:

```kotlin
// Illustrative — feature/<name>/presentation, login/LoginScreen.kt
@Composable
internal fun LoginScreen(state: LoginUiState, onEvent: (LoginUiEvent) -> Unit) {
    ScreenScaffold(topBar = { TopBar(title = stringResource(Res.string.login_title)) }) { contentPadding ->
        Box(Modifier.fillMaxSize()) {
            AdaptiveFormLayout(
                modifier = Modifier.padding(contentPadding),
                header = { Text(stringResource(Res.string.login_title), style = MaterialTheme.typography.headlineMedium) },
                logo = { Image(painterResource(Res.drawable.login_logo), contentDescription = null) },  // decorative
            ) {
                InputField(
                    value = state.username.value,
                    onValueChange = { onEvent(LoginUiEvent.FieldChanged(LoginField.USERNAME, it)) },
                    label = stringResource(Res.string.login_username),
                    supportingText = state.username.error?.takeIf { state.showErrors }?.asString(),
                    isError = state.showErrors && !state.username.isValid,
                    modifier = Modifier.fillMaxWidth(),
                )
                PasswordField(
                    value = state.password.value,
                    onValueChange = { onEvent(LoginUiEvent.FieldChanged(LoginField.PASSWORD, it)) },
                    onVisibilityChange = { onEvent(LoginUiEvent.PasswordVisibilityChanged(it)) },
                    visible = state.isPasswordVisible,
                    label = stringResource(Res.string.login_password),
                    supportingText = state.password.error?.takeIf { state.showErrors }?.asString(),
                    isError = state.showErrors && !state.password.isValid,
                    modifier = Modifier.fillMaxWidth(),
                )
                BoxButton(
                    text = stringResource(Res.string.login_submit),
                    onClick = { onEvent(LoginUiEvent.Submit) },
                    enabled = state.canSubmit,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            LoadingOverlay(visible = state.isSubmitting, mode = LoadingMode.Blocking)   // drawn over the form
        }
    }
}
```

### Shorter example: `AdaptiveResultLayout` (illustrative)

Elements disappear: the phone on its side drops the illustration to save vertical space.

```kotlin
private val ResultMaxWidth = 480.dp

/** A success or confirmation page: illustration above the message, centered and capped on wide windows. */
@Composable
fun AdaptiveResultLayout(
    modifier: Modifier = Modifier,
    configuration: DeviceConfiguration = currentDeviceConfiguration(),
    illustration: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scrollState = rememberScrollState()
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(scrollState).padding(Spacing.L),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.Xl, Alignment.CenterVertically),
    ) {
        when (configuration) {
            DeviceConfiguration.MOBILE_LANDSCAPE -> Unit                    // no room: message only
            DeviceConfiguration.MOBILE_PORTRAIT,
            DeviceConfiguration.TABLET_PORTRAIT,
            DeviceConfiguration.TABLET_LANDSCAPE,
            DeviceConfiguration.DESKTOP,
            -> illustration?.invoke()
        }
        Column(
            modifier = Modifier.widthIn(max = ResultMaxWidth).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.L),
        ) {
            content()
        }
    }
}
```

This one branches only on one element, so `if (!configuration.isMobile || configuration == MOBILE_PORTRAIT)` would also do; the exhaustive `when` keeps the decision explicit for each configuration.

---

## Window insets and the safe area

**[KMP]** Both apps draw edge to edge: Android calls `enableEdgeToEdge()` in `MainActivity` (the bars are fully transparent, `SystemBarsFollowTheme`), and iOS shows the Compose view with `.ignoresSafeArea()` in `ContentView.swift`. Content goes under the status bar, navigation bar, notch, Dynamic Island and home indicator unless something pads it.

- **[Project]** **Inside `ScreenScaffold`** (every screen, **kmp-compose-architecture** [Screen anatomy](../kmp-compose-architecture/SKILL.md#screen-anatomy)): the top bar, the side cutouts and the keyboard are already handled, so forms add no `imePadding()`. Android's navigation bar shows the theme's background, below the content. The content lambda's `contentPadding` is the home indicator (iPhone; nothing on Android): a layout that scrolls puts it inside its scroll; one that doesn't takes it as `Modifier.padding(contentPadding)`. The layout does nothing else.
- **[Compose]** **No `ScreenScaffold`** (a full-screen layout used as the screen root): the layout's caller applies `Modifier.safeDrawingPadding()` (plus `imePadding()` for forms). The layout itself never decides.
- **[Compose]** Never `consumeWindowInsets(…)` without also applying padding for those insets somewhere above: consuming only marks insets as handled, it moves nothing, so the content stays under the bars.
- **[Compose]** In `MOBILE_LANDSCAPE` the display cutout and navigation bar are on the **sides**; `safeDrawingPadding()` / `ScreenScaffold` handle that. Don't hard-code start/end padding for it.

---

## List + detail

- **[Project]** **Within one route** (a filter panel beside results, settings categories beside a page, both driven by one ViewModel): an `AdaptiveSplitLayout` with two slots, side by side when `configuration.isWideScreen`, stacked or with the secondary pane hidden otherwise. The selection is screen state in the ViewModel.
- **[Project]** **Across routes** (a list route and a detail route, like `ArticlesRoute.List` / `ArticlesRoute.Detail`): never a layout that composes two Entries. The back stack draws them: mark the entries with `ListDetail.list { placeholder }` and `ListDetail.detail()`, open the detail with `navigator.goToInPlace(…)`, and `App()` passes `NavigationHost(twoPanes = currentDeviceConfiguration().isWideScreen)`. Live: articles, side by side on `TABLET_LANDSCAPE` and `DESKTOP`, one at a time otherwise, with `NoArticleSelected` in the empty detail pane. How it works (scenes, Back, ViewModels) is **kmp-navigation** [List + detail](../kmp-navigation/SKILL.md#list--detail-two-panes).
  - **The selection survives a layout change** because it is the back stack (`[List, Detail(7)]`), not screen state: turning the tablet to portrait shows article 7 alone, and turning it back shows both again. Keep it out of the ViewModels.
  - **Back** closes the detail pane first; the detail keeps its top-bar back button in both layouts.
  - **Test on a tablet-size window from any device:** `WindowOfSize(DpSize(1280.dp, 800.dp)) { App() }` (`core:testing`) makes `currentDeviceConfiguration()` see a tablet in landscape; changing the size in the test turns it (live: `AppUiTest.onATablet_theListAndTheArticleAreSideBySide_theSelectionOutlivesARotation_andBackClosesTheArticle`).

---

## Previews and tests

- **[Project]** One `@Preview` per **branch** (per group of configurations), `private`, in the layout file, with `@PreviewWrapper(AppPreviewWrapper::class)`, passing `configuration` explicitly and a matching size so the preview frame looks like the device:

  ```kotlin
  @Preview(widthDp = 411, heightDp = 891)
  @PreviewWrapper(AppPreviewWrapper::class)
  @Composable
  internal fun AdaptiveFormLayoutMobilePortraitPreview() {
      AdaptiveFormLayout(
          header = { Text("Welcome back") },
          configuration = DeviceConfiguration.MOBILE_PORTRAIT,
          logo = { Icon(AppIcons.Info, contentDescription = null) },
      ) { BoxButton(text = "Sign in", onClick = {}) }
  }

  @Preview(widthDp = 891, heightDp = 411)
  @PreviewWrapper(AppPreviewWrapper::class)
  @Composable
  internal fun AdaptiveFormLayoutMobileLandscapePreview() { /* MOBILE_LANDSCAPE */ }

  @Preview(widthDp = 1280, heightDp = 800)
  @PreviewWrapper(AppPreviewWrapper::class)
  @Composable
  internal fun AdaptiveFormLayoutWidePreview() { /* TABLET_LANDSCAPE */ }
  ```

  `import androidx.compose.ui.tooling.preview.Preview` (the common annotation; it has `widthDp` / `heightDp`). Preview text may be literal, like the design-system component previews.
- **[Project]** A Screen that uses a layout keeps its usual one-preview-per-state rule (**kmp-presentation-mvi**); it doesn't repeat every configuration.
- **[Project]** UI tests (`commonTest`, `runComposeUiTest`, **kmp-ui-testing**) render the layout once per branch with an explicit `configuration` and assert what must appear or disappear (the illustration is absent in `MOBILE_LANDSCAPE`; the form is reachable by scrolling). They run on the iOS simulator and as Android device tests.
- **[Project]** The mapping itself is unit-tested in `DeviceConfigurationTest` (host); a new boundary or configuration gets a case there. Kover excludes `@Composable` code, so layouts don't count toward the coverage floor.

---

## Working with Figma mockups

When Figma mockups are provided (Figma MCP), examine **all device-variant frames** of the same screen before deciding.

### Structural differences (→ adaptive layout)

- Elements appear in a **different order** across variants
- A component **exists in one variant but not another** (a side panel only on wide screens)
- The **layout direction changes** (Column on phones → Row on tablets)
- Content lives in **different containers** (full-bleed surface on phones → card on tablets)

### Responsive differences (→ responsive modifiers, NOT this skill)

- Same elements in the same order, just wider or narrower
- Only padding, margins or spacing change
- Text or icon size differs (use the type scale and tokens, not a branch)
- A grid shows more columns on wider screens with the same item composable (`GridCells.Adaptive`)

### Walkthrough

1. **List all variant frames** for the screen and map each to a `DeviceConfiguration` (by its width × height, using the table above).
2. For each variant, **trace the composable hierarchy** top to bottom.
3. **Compare the hierarchies**: if the tree shape differs, an adaptive layout is needed.
4. **Check other screens**: if they share the structural pattern, design one layout for all of them.
5. Hierarchies identical and only sizes or spacing change → `widthIn(max = …)`, `fillMaxWidth()`, tokens.
6. A variant the mockups don't cover (usually `MOBILE_LANDSCAPE` or `DESKTOP`) still needs a branch: group it with the nearest designed variant and say so in the layout's KDoc.

---

## Naming

| Thing | Pattern | Example |
| --- | --- | --- |
| Layout | `Adaptive<Purpose>Layout` in `core:designsystem` `layout/`, no project prefix ([Placement and naming](#placement-and-naming)) | `AdaptiveFormLayout` (illustrative) |
| Configuration parameter | `configuration: DeviceConfiguration = currentDeviceConfiguration()` | every layout |
| Main slot | `content`, last, as a trailing lambda | `content: @Composable ColumnScope.() -> Unit` |
| Preview | `Adaptive<Purpose>Layout<Branch>Preview`, one per branch | `AdaptiveFormLayoutMobilePortraitPreview` (illustrative) |
| Mapping test | `DeviceConfigurationTest` (host) | `DeviceConfigurationTest` |

---

## Checklist: creating an adaptive layout

- [ ] The tree is **structurally** different across configurations (rearranged, appearing/disappearing, different container), not just sized differently.
- [ ] Searched `core/designsystem/.../layout/` and `currentDeviceConfiguration` usages for a layout to reuse or extend.
- [ ] With Figma mockups, compared **all** screens for shared structural patterns and mapped every frame to a configuration.
- [ ] The layout is `layout/Adaptive<Purpose>Layout.kt` in `core:designsystem`, package `…core.designsystem.layout`, no prefix, not in `spec.js`.
- [ ] Signature: other required slots, `modifier`, `configuration: DeviceConfiguration = currentDeviceConfiguration()`, optional slots, the main content slot last (trailing lambda).
- [ ] `when (configuration)` is exhaustive with no `else`; configurations with the same structure share a branch; each branch builds a different tree.
- [ ] `modifier` on each branch's root; slot scopes match the branches; tokens and named constants only.
- [ ] No screen state in the layout; holders that must survive a switch (`ScrollState`) are created above the `when`.
- [ ] Insets come from the caller (`ScreenScaffold` and its `contentPadding`, `safeDrawingPadding()` without it); nothing consumed without padding.
- [ ] Two routes side by side → `ListDetail` entry metadata and `goToInPlace` (kmp-navigation), not a layout.
- [ ] A `private` preview per branch with explicit `configuration`, a matching `widthDp`/`heightDp` and `@PreviewWrapper(AppPreviewWrapper::class)`; UI tests per branch for what appears or disappears.
