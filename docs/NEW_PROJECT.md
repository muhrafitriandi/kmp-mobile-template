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
- This guide stays until step 3 is done.

Create your local, git-ignored `env.properties` (the keys are listed in README [CI](../README.md#ci) step 1, the format in `kmp-build-logic` [Environments](../.claude/skills/kmp-build-logic/SKILL.md#environments-dev--qa--prod); every build reads it), then check and commit:

```bash
git status
./gradlew ktlintFormat                    # the new package name changes the import order
./gradlew :androidApp:assembleDebug check
git add -A && git commit -m "chore: rename template to Acme Shop"
```

On a Mac, open `iosApp/iosApp.xcodeproj` and run the `Acme Shop Dev` scheme.

## 3. Replace the reference features

The template ships three reference features, reached from the articles list's overflow menu:

- **`articles`**: offline-first network + Room, paging, detail, deep links.
- **`settings`**: a typed DataStore store that feeds `AppTheme`, plus the app version and environment.
- **`registration`**: the form validation sample (ADR 0012): domain rules checked again by the use case, a `FormSchema` with an async username check, submit with focus, and a confirmation. It stores the profile in DataStore and has no backend.

Most apps keep `settings`, replace `articles`, and delete `registration` once their first form exists. Build your first feature **before** deleting either one: Room needs at least one entity and the app needs a start route.

1. Generate it: `bash scripts/new-feature.sh <name>`, or `bash scripts/new-feature.sh <name> --remote v1/<path>/` when it calls a backend (its first typed request, ADR 0016), then `./gradlew check` (the untouched output passes). This creates the four modules, the route group and an empty `Home` screen, and wires them into `App()`, `settings.gradle.kts` and `:coverage`.
2. Fill it in with the feature checklist in `kmp-project-conventions`, using `articles` (network + Room), `settings` (DataStore) or `registration` (a form) as the example for each layer.
3. Add your entities and DAO in `core/database` (`AppDatabase`, `CoreDatabaseModule`).
4. Make your screen the start route in `App.kt`.

Then delete `articles` (each item below references it at compile time):

- [ ] `feature/articles/` and its four `include(":feature:articles:…")` lines in `settings.gradle.kts`
- [ ] `composeApp/build.gradle.kts`: the `projects.feature.articles.*` dependencies
- [ ] `coverage/build.gradle.kts`: the `kover(projects.feature.articles.*)` lines
- [ ] `composeApp`: `App.kt` (start route + `articlesEntries`), `AppUiTest.kt` (fake repository), `di/KoinGraphTest.kt` (device test)
- [ ] `core/navigation`: `route/ArticlesRoute.kt`, its line in `RouteSerializers.kt` and in `RouteSerializersTest.kt`
- [ ] `core/database`: the `articles/` package (entities + DAO), `articleDao()` in `AppDatabase` and `CoreDatabaseModule`, the tests `articles/ArticleDaoIntegrationTest.kt`, `AppDatabaseMigrationIntegrationTest.kt` and `ExportedSchemaTest.kt`
- [ ] Database history: since no app has shipped yet, start over at `version = 1` with no `autoMigrations` and delete `core/database/schemas/`. Room exports the new v1 schema on the next build. Write the first migration test with your first schema change (`kmp-data-layer`).
- [ ] The API base URLs in `env.properties` and the repo Variables (they point at the Spaceflight News API)

To delete `settings` too (the app then uses the system theme):

- [ ] `feature/settings/`, its `include` lines, its `composeApp` dependencies (including `projects.feature.settings.testing` in `commonTest`) and its `kover` lines
- [ ] `composeApp`: `settingsEntries` in `App.kt`; the fake settings repository in `AppUiTest.kt`; `SettingsRepository` and `theSettingsSample_isTheOneAppearanceSource` in `di/KoinGraphTest.kt`. The shell keeps `AppearanceViewModel`: with no `AppearanceSource` bound, it follows the system theme
- [ ] `core/navigation`: `route/SettingsRoute.kt` and its lines in `RouteSerializers.kt` and `RouteSerializersTest.kt`
- [ ] If you keep `articles`: its Settings menu item (`SettingsClicked` / `OpenSettings` in `ArticleListContract`, `ArticleListViewModel`, `ArticleListEntry`, the item in `ArticleListMenu` (`ArticleListScreen`) and its `articles_list_settings` string, `theSettingsAction_opensSettings` in `ArticleListViewModelTest`, `theSettingsAction_opensAnotherFeature_andBackReturns` in `AppUiTest`)

To delete `registration`:

- [ ] `feature/registration/`, its four `include` lines, its `composeApp` dependencies (including `projects.feature.registration.testing` in `commonTest`) and its `kover` lines
- [ ] `composeApp`: `registrationEntries` in `App.kt`; in `AppUiTest.kt` the `FakeProfileRepository` / `ProfileRepository` lines and `theFormSampleAction_opensTheRegistrationForm_andBackReturns`; `ProfileRepository` in `di/KoinGraphTest.kt`
- [ ] `core/navigation`: `route/RegistrationRoute.kt` and its lines in `RouteSerializers.kt` and `RouteSerializersTest.kt`
- [ ] If you keep `articles`: its form sample menu item (`FormSampleClicked` / `OpenFormSample` in `ArticleListContract`, `ArticleListViewModel`, `ArticleListEntry`, the item in `ArticleListMenu` and its `articles_list_form_sample` string, the menu tests in `ArticleListViewModelTest` and `ArticleListUiTest`)
- [ ] The `ProfileRepository` lines in the `kmp-ui-testing` skill's `AppUiTest` excerpt (`check-skills` skips the other excerpts that quote the sample)

Then `./gradlew ktlintFormat generateModuleGraph check` (this list was checked that way).

The optional design-system catalog (`core:designsystem-catalog`, ADR 0014: `ReceiptSummary`, `ChatBubble`, `Timeline` and 11 more) is used by no feature. To use a component, add `implementation(projects.core.designsystemCatalog)` to that feature's `presentation` module. To delete it:

- [ ] `core/designsystem-catalog/`, its `include` line in `settings.gradle.kts` and its `kover` line in `coverage/build.gradle.kts`
- [ ] Its 14 entries in `docs/design-system/scripts/spec.js` (`"module": "catalog"`) and their renderers in `scripts/components.js`, or leave the playground as is and remove only the module: the kit's parity test checks only `"module": "kit"`

Mentions of the samples in comments and docs (design-system components, skills, `ARCHITECTURE.md` examples) don't break anything; update them when you touch those files.

```bash
./gradlew generateModuleGraph   # the graph in docs/ARCHITECTURE.md follows the new modules
./gradlew :androidApp:assembleDebug check
./gradlew connectedAndroidDeviceTest   # emulator or device
```

## 4. Repository setup

Follow README [CI](../README.md#ci) once: repo Variables for every `env.properties` key, the Renovate app, "Allow GitHub Actions to create and approve pull requests", and branch protection on `main` that requires `ci`.

Before the first release, add the signing secrets ([RELEASE.md, Signing secrets](RELEASE.md#signing-secrets)):

- [ ] Android: `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD` (your own upload key, never the template's)
- [ ] iOS: `IOS_CERTIFICATE_P12_BASE64`, `IOS_CERTIFICATE_PASSWORD`, `IOS_PROVISIONING_PROFILE_BASE64` (for your prod bundle id) and the Variable `IOS_TEAM_ID`
- [ ] The `PROD_*` Variables: the release builds `prod`
- [ ] Label a PR `release-dry-run` once to check both release builds

## 5. Keep in sync

- After adding or rewiring a module: `./gradlew generateModuleGraph` (`check` fails otherwise).
- After changing `AppEnvironment` or the app id/name: `./gradlew generateIosEnvironmentConfigs`.
- API docs: `./gradlew :documentation:dokkaGenerate`, output in `documentation/build/dokka/html`.

## 6. Finish

Once the first feature replaces `articles` and the checks pass, delete this guide (`git rm docs/NEW_PROJECT.md`). Everything in it that stays useful is in `CLAUDE.md` and the skills.
