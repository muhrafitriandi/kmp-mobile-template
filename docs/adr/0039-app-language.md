# 0039. The app's language is the system's setting

- Status: Proposed
- Date: 2026-12-25
- Decided by: KMP-6301 in `docs/ROADMAP.md`

## Context and problem statement

A user may want this app in another language than their phone. Texts, dates, numbers and the language sent to the server then have to change together, and stay changed after a restart.

## Considered options

1. **The system's own setting:** Android 13 and iOS both keep a language per app and give it to the app like the phone's.
2. **A choice stored by the app.** Compose resources, the platforms' formatters and system dialogs all read the system's language, so each would need its own override, and iOS has no public one.
3. **AppCompat's language API**, which brings option 1 to Android 12 and older. It needs AppCompat's activity and theme, which this app doesn't use.

## Decision

Option 1.

1. The app says which languages it has: `locales_config.xml` on Android and `CFBundleLocalizations` on iOS. `LocalizationTest` compares both with `AppLanguages.supported`.
2. The settings screen shows the current language and opens the system's page with `ExternalActions.openLanguageSettings()`. Where Android has no such page (12 and older), the row isn't shown.
3. **Dates and numbers are written where they are drawn.** On Android a ViewModel lives on when the language changes, so text that a mapper wrote would stay in the old language. A UI model carries the `LocalDate`. This replaces the part of [ADR 0034](0034-date-display-types.md) that let a mapper write a date, and a test keeps `LocaleFormat` and `MoneyFormat` out of mappers.

## Consequences

- Good: nothing to store, and nothing to keep in step. `AppLanguageTest` checks texts, dates and `Accept-Language` on a device.
- Bad: on Android 12 and older the app follows the phone.
- Bad: text that came from a server and is kept on the device stays in its old language until the next refresh.
- Bad: iOS closes the app when its language changes, as it does for every app.