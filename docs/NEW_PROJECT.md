# Start a new project from this template

From a fresh copy of the template to your own app, building on Android and iOS. Do the steps in order.

## 1. Get a copy

Use **"Use this template"** on GitHub (or clone and push to a new repository), then clone your new repository. You need JDK 21, the Android SDK and, for iOS, Xcode on a Mac. Install [Lefthook](https://lefthook.dev) and run `lefthook install` once.

## 2. Rename

One script changes the package, application id, app name, Gradle project name and repository URL everywhere: source folders, `package`/`import` lines, the version catalog, the iOS xcconfigs and schemes, the Room schema folder, skills and docs.

```bash
bash scripts/rename-template.sh --package com.acme.shop --app-name "Acme Shop" --repo-url https://github.com/acme/shop
```

- `--package` is the root package **and** the application id (`com.acme.shop`, `com.acme.shop.dev`, `com.acme.shop.qa`).
- `--app-name` is the display name ("Acme Shop", "Acme Shop Dev", …). Classes get it without spaces (`AcmeShopApplication`).
- It refuses to run on a tree with uncommitted changes and fails if anything still mentions the template afterwards.
- It strips what only the template repo needs: `docs/ROADMAP.md`, `CHANGELOG.md`, the `<!-- template-only -->` blocks in `README.md`, `CLAUDE.md` and `docs/ARCHITECTURE.md`, and itself. The version restarts at `0.1.0` (release-please manifest, version catalog, iOS `Config.xcconfig`).
- It asks whether to remove the sample features with `scripts/remove-samples.sh` (step 3) in the same diff; `--remove-samples` or `--keep-samples` answers ahead (a run without a terminal keeps them).
- This guide stays until step 3 is done.

Create your local, git-ignored `env.properties` (the keys are listed in README [CI](../README.md#ci) step 1, the format in `kmp-build-logic` [Environments](../.claude/skills/kmp-build-logic/SKILL.md#environments-dev--qa--prod); every build reads it), then check and commit:

```bash
git status
./gradlew ktlintFormat generateModuleGraph   # the new package name changes the import order
./gradlew -p build-logic ktlintFormat            # build-logic is an included build, formatted on its own
./gradlew :androidApp:assembleDevDebug check
git add -A && git commit -m "chore: rename template to Acme Shop"
```

On a Mac, open `iosApp/iosApp.xcodeproj` and run the `Acme Shop Dev` scheme.

## 3. Replace the reference features

The template ships six reference features. `articles` is the start route; the others are reached from its overflow menu:

- **`articles`**: offline-first network + Room, paging, detail, deep links.
- **`settings`**: a typed DataStore store that feeds `AppTheme`, plus the app version and environment.
- **`registration`**: the form validation sample (ADR 0012): domain rules checked again by the use case, a `FormSchema` with an async username check, submit with focus, and a confirmation. It stores the profile in DataStore and has no backend.
- **`backgroundtasks`**: background work through `core:background` (one-time, unique, network, retry, failure, cancel, periodic, and a timer that saves each second it counts), each with a timeline in Room of what happened after a tap. `articles` also declares a real periodic refresh.
- **`publishers`**: an offline-first list without paging (`OfflineFirstItem` with the whole list as one item): the shape for categories, countries and other lists the server sends in one response.
- **`webpages`**: web pages inside the app through `core:webview`: a website of the allowed sites (add `kotlinlang.org` to `DEV_CORE_WEBVIEW_ALLOWED_SITES_STRING` to see it), and a page that ships with the app and exchanges typed messages with it. Only a `presentation` module, because it has no data of its own.
- **`reports`**: a flow of three screens (topic, details, review and send) over one draft in an encrypted temporary store, so it survives a restart and never stays behind. The shape for any flow of several screens; it has no backend, so sending only checks the connection.
- **`reminders`**: the user asks for a reminder, with a picture if they like, the app asks for the permission, and the notification opens the screen again. Its buttons, "Done" and "Remind me again", work without opening the app. Only a `presentation` module, because the system keeps the reminder.
- **`privatenote`**: a note that opens only after the phone's owner is confirmed, and closes when the user leaves. Only a `presentation` module.

Keep them while they help as examples, or remove them in one step. `scripts/rename-template.sh` asks; later, run it yourself on a clean tree:

```bash
bash scripts/remove-samples.sh                   # all six
bash scripts/remove-samples.sh --keep-settings   # keep settings (the theme switch, app version and environment)
./gradlew ktlintFormat generateModuleGraph check
```

It removes the samples' modules, routes, entries, Room tables and schemas, strings and tests, and every place that wires them in (`settings.gradle.kts`, `:composeApp`, `:coverage`, `RouteSerializers.kt`, `AppDatabase`, `KoinGraphTest`, the baseline-profile journey). What is left is an empty shell that passes `check`:

- The start route is `ShellRoute.Home` (`core/navigation/.../route/ShellRoute.kt`), an empty screen in `:composeApp` (`ShellHome.kt`, with its strings).
- `AppDatabase` is at `version = 1` with one `PlaceholderEntity`, because Room needs a table. Replace it with your first feature's entities and keep version 1 until the app ships. Room exports the new v1 schema on the next build.
- Without `settings`, nothing binds an `AppearanceSource`, so the app follows the system theme.
- `core:platform` stays (`ExternalActions`, with no caller left, and `LanguageSetting`, which the shell applies: only the list to pick from goes with the settings sample).
- `core:notification` stays, with no caller left. Put your own icon in its `core_notification_icon.xml` (Android draws only the shape) and your own sound beside its `reminder_bell.wav`, or delete the module, and with it the permission and the `Sounds` folder of the Xcode project.
- `core:unlock` stays, with no caller left. Without it, delete the module, `NSFaceIDUsageDescription` in `iosApp/iosApp/Info.plist` and `InfoPlist.xcstrings`; with it, write that text for your app.
- `core:webview` stays, with no caller left. Name your sites in `<ENV>_CORE_WEBVIEW_ALLOWED_SITES_STRING`, or leave `none`.
- `core:background` stays, with no task declared: `BackgroundWork.start()` then schedules nothing. See [Background work on iOS](#background-work-on-ios) for the `Info.plist` keys.
- The shell's own tests keep running on a fake feature in `core:testing` (`AppShellUiTest`, `NavigationHostUiTest`, `ProcessDeathUiTest`).
- Still yours to change: the API base URLs in `env.properties` and the repo Variables (they point at the Spaceflight News API), and mentions of the samples in docs. The script prints the `git grep` that finds them; skill excerpts that quote a removed sample are skipped by `check-skills`.

How it knows what to remove: shared files mark sample code with `// sample:<name>` at the end of a line, `// sample:start <names>` … `// sample:end` around a block, `// shell:<name> <code>` for the line that takes its place, and `// sample:file <name>` for a whole file. Keep the markers when you edit those files while the samples are still there.

Then build your first feature:

1. Generate it: `bash scripts/new-feature.sh <name> [--with-form] [--with-background-task] [--remote v1/<path>/] [--model <Model>]`, then `./gradlew check` (the untouched output passes). It writes the four modules in the reference shape and wires them into `App()`, `settings.gradle.kts`, `core:navigation` and `:coverage`:
   - `domain`: the model (`orders` → `Order`, or `--model`), `<Name>Error`, the repository interface (observe + refresh) and its two use cases, with tests;
   - `data`: an in-memory repository, so the feature runs from the first build (`--remote` adds the serialization plugin, `core:network` and the first typed request, ADR 0016);
   - `testing`: `Fake<Model>Repository` and an `a<Model>()` builder;
   - `presentation`: a list screen on `LoadState` (`StatefulContent`, pull to refresh, `collectIntoState`, failures as user messages), its strings in every app language, a ViewModel test and a UI test;
   - `--with-form`: also a `create` screen with a validated form that saves through the repository (`new-screen.sh <name> create --with-form`);
   - `--with-background-task`: also a periodic background sync of the repository in `data/background/` (`<Name>Tasks.kt`, a handler and its test; `kmp-background-work`).

   On the empty shell the first feature becomes the start route and replaces `ShellHome.kt` and `ShellRoute`. Next to the samples, make it the start route in `App.kt` yourself if you want it first.
2. Add screens: `bash scripts/new-screen.sh <name> <screen>` (a screen with a back button and a `LoadState` slot) or `--with-form` (rules in the domain, a use case that validates again, the repository command in the interface, implementation and fake, and the form screen).
3. Fill it in with the feature checklist in `kmp-project-conventions`: shape the model after the API, then replace the in-memory repository with data sources. Use `articles` (network + Room), `settings` (DataStore) or `registration` (a form) as the example for each layer, from the template repository if you removed them.
4. Add your tables: `bash scripts/new-table.sh <feature> <Model>` writes the entity, the DAO, the `AppDatabase` entries, the binding in `CoreDatabaseModule` and the tests. After `remove-samples.sh`, the first table replaces `PlaceholderEntity` at version 1 (no release has shipped yet); each later one bumps the version with an auto-migration and a migration test. Build once to export the schema, and commit `core/database/schemas` with the change (`kmp-data-layer` "Adding an entity"). Tables go in `AppDatabase`; a second database needs a reason (ADR 0026), and `--database <Name>Database --reason "<why>"` creates it with its first table.
5. Add a preferences file: `bash scripts/new-store.sh <feature> <Name>` writes the stored class, its serializer and file name, the store class and its tests. Add `--preload` only when the first frame shows what it holds (a theme, a language): the launch waits for it, and `--temporary` for a draft that several screens edit, which is over after a while (`kmp-data-layer` "DataStore").
6. A concern several features share, with real surface area (a payments or location SDK wrapper), gets its own core module: `bash scripts/new-core-module.sh <name> --for data|presentation`, which also writes a Proposed ADR to fill in (`kmp-module-structure`).

### Background work on iOS

`iosApp/iosApp/Info.plist` declares two background windows, `$(PRODUCT_BUNDLE_IDENTIFIER).background.refresh` and `.background.processing` (`BGTaskSchedulerPermittedIdentifiers`), and the background modes `fetch` and `processing` (`UIBackgroundModes`). Every task of every feature runs in one of them, so a new task needs no `Info.plist` change.

- **Keep them** if the app declares any background task (the generator's `--with-background-task`, or your own, `kmp-background-work`).
- **Remove both keys** if the app has no background work: App Review asks what each declared background mode is for, and an unused one is a reason to reject. `core:background` registers only the windows `Info.plist` lists (iOS would throw on any other), so without the keys it registers and submits nothing.
- Background work on iOS is never guaranteed: nothing runs after a force-quit, while Background App Refresh is off, or while the app is in the foreground. Keep each feature's foreground refresh.

Mentions of the samples in comments and docs (design-system components, skills, `ARCHITECTURE.md` examples) don't break anything; update them when you touch those files.

```bash
./gradlew generateModuleGraph   # the graph in docs/ARCHITECTURE.md follows the new modules
./gradlew :androidApp:assembleDevDebug check
./gradlew connectedAndroidDeviceTest   # emulator or device
```

## 4. Repository setup

Follow README [CI](../README.md#ci) once: repo Variables for every `env.properties` key, "Allow GitHub Actions to create and approve pull requests", and branch protection on `main` that requires `ci`.

Before the first release, add the signing secrets ([RELEASE.md, Signing secrets](RELEASE.md#signing-secrets)):

- [ ] Android: `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD` (your own upload key, never the template's)
- [ ] iOS: `IOS_CERTIFICATE_P12_BASE64`, `IOS_CERTIFICATE_PASSWORD`, `IOS_PROVISIONING_PROFILE_BASE64` (for your prod bundle id) and the Variable `IOS_TEAM_ID`
- [ ] The `PROD_*` Variables: the release builds `prod`
- [ ] iOS: your app's address in the App Store, in `composeApp/src/iosMain/.../update/StorePage.ios.kt` ("Update" opens the store's start page until then)
- [ ] iOS: what your app collects, in `iosApp/iosApp/PrivacyInfo.xcprivacy` ([RELEASE.md, The iOS privacy file](RELEASE.md#the-ios-privacy-file))
- [ ] iOS: whether the encryption answer is true for your app ([RELEASE.md, The iOS encryption answer](RELEASE.md#the-ios-encryption-answer))
- [ ] Crash reports: your own Firebase project and its files ([RELEASE.md, Crash reports](RELEASE.md#crash-reports)). Without them the app only logs
- [ ] Label a PR `release-dry-run` once to check both release builds

## 5. Keep in sync

- After adding or rewiring a module: `./gradlew generateModuleGraph` (`check` fails otherwise).
- After changing `AppEnvironment` or the app id/name: `./gradlew generateIosEnvironmentConfigs`.
- API docs: `./gradlew :documentation:dokkaGenerate`, output in `documentation/build/dokka/html`.

## 6. Finish

Once the first feature replaces `articles` and the checks pass, delete this guide (`git rm docs/NEW_PROJECT.md`). Everything in it that stays useful is in `CLAUDE.md` and the skills.
