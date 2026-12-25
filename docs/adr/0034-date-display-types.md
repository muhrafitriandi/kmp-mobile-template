# 0034. Dates are shown through `DateDisplay` types, formatted by the platform

- Status: Proposed
- Date: 2026-12-25
- Decided by: KMP-5501 in `docs/ROADMAP.md`

## Context and problem statement

`LocaleFormat` could write one kind of date (the locale's medium one) and a time. Apps need more: other lengths, only some parts ("Dec 2026"), a prescribed format, a date with a time, "yesterday", a range. kotlinx-datetime has no localized names, so the platforms' formatters do the work, and they don't offer the same things: Android's `java.time` has no way to turn the wanted parts into a locale's pattern. Only Android's own ICU (`android.icu`) has that, relative times and ranges, and it doesn't exist on the JVM that runs host tests.

## Decision

1. A sealed `DateDisplay` names the format: `Style`, `Skeleton` or `Pattern`. No raw format strings in the functions, so what a string means (parts or an exact order) is always visible.
2. A platform supplies only patterns and names (`DatePatterns.kt`, internal). Everything else is common code: the hour cycle, the units of a relative time, the limits.
3. The default is the medium style. It works in a mapper, whose tests run on the JVM. Skeletons, relative times and ranges are formatted where they are drawn, as times already are; their test is `DatePatternsContractIntegrationTest`, on a device and the simulator.
4. A pattern accepts only letters both platforms read the same way. `YYYY`, the year of the week, is refused: it shows the next year in the last days of December.
5. Not included: a date format setting inside the app, and calendars other than the Gregorian.

## Considered options

- **ICU4J in host tests**, so mappers could format skeletons: a large library for tests alone, and its data differs from the device's.
- **The skeleton as the default**: every mapper test with a date would fail on the JVM.
- **An own table of patterns per locale**: works everywhere, and has to be maintained for every language.

## Consequences

- A label formatted where it is drawn also follows a language change at once.
- A mapper that uses a skeleton fails in its host test with "not mocked"; the KDoc of `DateDisplay.Skeleton` says where it belongs.
- The platforms may differ in small words and spaces ("at" between a date and a time), because each uses its own version of the Unicode locale data.
