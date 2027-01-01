# Skills index

Project skills for this KMP app (Android + iOS). Each skill owns **one** responsibility. When two skills seem to overlap, the owner listed here wins, and `kmp-project-conventions` wins every remaining conflict ([ADR 0002](../../docs/adr/0002-single-source-of-truth-for-stack-and-conventions.md)).

## Ownership rules

- **The tech stack is listed only in `kmp-project-conventions` [Approved stack](kmp-project-conventions/SKILL.md#7-approved-stack).** Other skills link there instead of listing libraries or versions.
- **Layer rules** (what goes in domain/data/presentation) are listed only in `kmp-clean-architecture`.
- **Module layout and the dependency matrix** are listed only in `kmp-module-structure`.
- **Gradle/catalog mechanics** are listed only in `kmp-build-logic`.
- **HTTP plumbing** (client, envelope, headers, `safeApiCall`) is listed only in `kmp-network`.
- Every skill is Kotlin Multiplatform. There are no Android-only or iOS-only skills.

## Skills

| Skill | Owns |
| --- | --- |
| **Foundation** | |
| `kmp-project-conventions` | approved stack, golden rules, feature checklist, naming, testing requirements, definition of done |
| `kmp-clean-architecture` | dependency rule, layer responsibilities, model types and mapping, use cases, errors across layers |
| `kmp-module-structure` | `:androidApp`/`:composeApp`/`core:*`/`feature:*` modules, allowed dependencies, where code lives, the generators, removing the samples |
| `kmp-build-logic` | `build-logic` convention plugins, which plugin per module, version catalog rules, adding a library, environments (dev/qa/prod), release signing, code style + Detekt |
| **Layers** | |
| `kmp-data-layer` | repositories, data sources (`…Impl`, error boundary), request/response models, Room 3, typed DataStore, pagination, token storage |
| `kmp-network` | `core:network`: HttpClient, `BaseResponse` envelope, `safeApiCall`, headers, timeouts/retry/logging, endpoints, connectivity, certificate pinning |
| `kmp-error-handling` | `Result` (`Success`/`Failure`), `Error`, `DataError` (`Network`/`Api`/`Local`), feature errors, helpers, `safeDbCall`, who catches what, error → `UiText` |
| `kmp-di-koin` | Koin annotations + compiler plugin, module classes, platform bindings, starting Koin |
| `kmp-navigation` | Navigation 3, `NavRoute` and the route groups in `core:navigation`, `Navigator`, `NavigationHost`, `<feature>Entries`, shared flow ViewModels |
| `kmp-presentation-mvi` | Contract / ViewModel / Entry / Screen, `MviViewModel`, effects, UI models, `UiText`, loading states, process death |
| `kmp-background-work` | `core:background`: task definitions, handlers, `BackgroundScheduler`, periodic declarations, WorkManager / `BGTaskScheduler`, the platform support matrix, background QA |
| `kmp-form-validation` | typed rules (domain), `FormSchema` / `FormState` reducers, error display policy, backend field errors |
| **Compose UI** | |
| `kmp-compose-architecture` | screen-level structure: stability, recomposition, state ownership, side effects, lazy lists |
| `kmp-compose-components` | individual components, design-system reuse, `AppTheme`, `LoadingOverlay`, the design system spec + component naming, string naming, previews, modifiers, slots |
| `compose-adaptive-layouts` | structurally different layouts per window size (`DeviceConfiguration`) |
| **Testing** | |
| `kmp-unit-testing` | in-memory tests: break-vector method, fakes, Turbine, ViewModels, use cases |
| `kmp-integration-testing` | tests crossing I/O: MockEngine, in-memory Room, migrations |
| `kmp-ui-testing` | `runComposeUiTest` on device + iOS simulator, screen states, E2E, robots |
| `kmp-kover-setup` | Kover coverage: one merged floor in `:coverage`, per-module reports, exclusions, adding a module |
| **Kotlin** | |
| `kotlin-coroutines` | suspend, cancellation, scopes, synchronization, blocking code |
| `kotlin-flows` | Flow types, operators, `stateIn`/`shareIn`, backpressure, collection |
| **Workflow** | |
| `git-commit` | atomic Conventional Commits, **only when the user asks** |

## Adding or changing a skill

1. Check this table first. Extend the owning skill instead of creating an overlapping one.
2. The frontmatter needs `name` (same as the folder) and a `description` that says when to trigger it.
3. Link to the owner skills for the stack, layers and modules. Don't copy them.
4. Update this index in the same change.

### Start from `_TEMPLATE.md`

Copy [`_TEMPLATE.md`](_TEMPLATE.md) to `<skill-name>/SKILL.md`. It has two variants: a **knowledge skill** (how code is written: most skills) and a **workflow skill** (a procedure such as `git-commit`). Keep its section order. Delete the optional sections you don't need instead of leaving them empty, and delete every guidance comment.

### Writing rules

- **One owner per topic.** A rule lives in exactly one skill; the others link to it ([Ownership rules](#ownership-rules)).
- **Every rule is tagged and justified.** `[Project]` for this project's mandatory rules (name what enforces it: a Konsist test, a convention plugin, a parity test, or "not enforced"), plus one or two general tags (`[KMP]`, `[Compose]`, `[Kotlin]`, …). Each rule says *why*.
- **Examples are marked.** `(live code)` with its path, copied word for word; the reference feature's code by its feature name; everything else **illustrative**. Illustrative code still follows every project rule: naming, tokens, error types, the right source set (`commonMain` vs `androidMain`/`iosMain`).
- **Names are real.** Every name in backticks exists in the code, the catalog or a library on the classpath, or is marked illustrative.
- **No version numbers** outside the "Versions … last checked" line; the version catalog is authoritative.
- **No project prefix** in component or class names (`kmp-compose-components` naming rule).
- **Reusable as is.** A skill must stay correct after the rename script and after the reference feature is deleted: reference-feature names are marked, app names and ids never appear in rules, and the text says "this project", never "the template".

### Size

About 150–600 lines. Above that, move long reference material (full file listings, option tables) to `<skill>/references/*.md`, as `kmp-build-logic` does, and link it from the skill.

### Done means

`node scripts/check-skills.mjs` passes, locally and in CI (`ci`, and `scaffold` for a new project) — add `--strict` to also catch comments added inside live code. It checks every point below that a script can: description length, frontmatter name, links and anchors, live excerpts against the sources (`SKILL.md` and `references/`), `§`, and project identity.

- Every live excerpt matches the code word for word, and every backticked name exists.
- Every link to another skill or section resolves; no rule contradicts the owner skill.
- Sections are linked with Markdown anchors (`[Heading](#heading)`, `[Heading](../<skill>/SKILL.md#heading)`), never with `§`.
- No project identity: the root package is written `<base package>` and the app class prefix `<AppName>`; only the reference feature (`articles`) is named, as the example to copy.
- The frontmatter `name` matches the folder, and this index's row describes what the skill owns.
