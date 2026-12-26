# 0039. The user picks the app's language in the app

- Status: Proposed
- Date: 2026-12-26
- Decided by: KMP-6301 in `docs/ROADMAP.md`

## Context and problem statement

A user may want this app in another language than their phone. Texts, dates, numbers and the language sent to the server then have to change together, at once, and stay changed after a restart, on every supported version: Android 8 and later, and iOS.

## Considered options

1. **Only the system's own page.** Nothing to build, but Android has that page since version 13, and the user leaves the app to find it.
2. **A list in the app, over the system's own setting where there is one.**
3. **AppCompat's language API**, which does option 2 on Android. It needs AppCompat's activity and theme, which this app doesn't use, and does nothing for iOS.

## Decision

Option 2: `LanguageSetting` in `core:platform`, a flow of the choice (null follows the phone) and `select(language)`. Every layer reads the result through `CurrentLanguage` in `core:common`.

| Where | Who stores it | How it shows |
| --- | --- | --- |
| Android 13+ | the system (`LocaleManager`), so its page and the app always agree | the system tells the open activity, which draws everything again |
| Android 8 to 12 | the app, in a DataStore file ([ADR 0040](0040-core-platform-dependencies.md)) | the app gives the language to the process and to every activity, the open one and each new one, which draws everything again |
| iOS | the app's `AppleLanguages`, which the Settings app writes too | the choice itself makes the app draw everything again |

`InLanguage` in the app shell does the drawing, and the screen keeps its state. `MainActivity` declares `configChanges="locale|layoutDirection|screenLayout"` (Android 13+ reports the last one the first time an app gets a language of its own): otherwise Android closes and opens its window, and the screen is black for up to 0.2 s.

1. **`AppLanguage` is the one list,** an enum, so a `when` over it stops compiling when a language is added. The settings show every language in it, under its name in itself. `LocalizationTest` compares it with `locales_config.xml` on Android and `CFBundleLocalizations` on iOS.
2. **The phone's own variant is kept:** English on a British phone is "en-GB", so its dates stay British.
3. **Logic that differs per language asks `CurrentLanguage`.** Its `language: StateFlow<AppLanguage>` is what the app shows now, also while it follows the phone. Domain, data and presentation may all use it, because `core:common` holds the interface and `core:platform` the implementation. They never read the platform's locale: it can be another one than the app's, and a test can't set it. A Konsist rule checks that.
4. **The language is set before anything uses it.** On Android 8 to 12 `LanguagePreload` holds the first screen until the file is read ([ADR 0023](0023-preload-what-the-first-frame-shows.md)), and `TaskRunner` awaits the same preloads before a background task.
5. **Dates and numbers are written where they are drawn.** A ViewModel lives on when the language changes, so text that a mapper wrote would stay in the old language. A UI model carries the `LocalDate`. This replaces the part of [ADR 0034](0034-date-display-types.md) that let a mapper write a date, and a test keeps `LocaleFormat` and `MoneyFormat` out of mappers.

## Consequences

- Good: every supported version has the choice, and no library was added. `AppLanguageTest` (Android) and `AppLanguageUiTest` (iOS) check texts, dates and `Accept-Language` together.
- Bad: on Android 8 to 12 the app changes the language of an open screen with `Resources.updateConfiguration`, which Android has deprecated. Its replacement needs a new screen, which flashes. Those versions no longer change, and `AppLanguageTest` runs there.
- Bad: what was set once for a screen now has to survive the change. `enableEdgeToEdge` sets the bars to the phone's theme again for every change the activity handles itself, so `SystemBarsFollowTheme` sets the app's after it (`SystemBarsFollowThemeTest`).
- Bad: a phone updated from Android 12 to 13 follows the phone again until the user picks a language once more.
- Bad: on iOS, windows the system draws (permission questions, the photo picker) take the new language after the app is started again. Apple documents `AppleLanguages` as the user's preference, not that an app may write its own.
- Bad: text that came from a server and is kept on the device stays in its old language until the next refresh.
- Not covered: a right-to-left language. Android mirrors the layout with the language; on iOS the layout direction would need the same treatment as the texts. The app ships none.