# Skills index

Project skills for the KMP mobile template (Android + iOS). Each skill owns **one** responsibility. When two skills seem to overlap, the owner listed here wins, and `kmp-mobile-app-template` wins every remaining conflict ([ADR 0002](../../docs/adr/0002-single-source-of-truth-for-stack-and-conventions.md)).

## Ownership rules

- **The tech stack is listed only in `kmp-mobile-app-template` §7 Approved stack.** Other skills link there instead of listing libraries or versions.
- **Layer rules** (what goes in domain/data/presentation) are listed only in `kmp-clean-architecture`.
- **Module layout and the dependency matrix** are listed only in `kmp-module-structure`.
- **Gradle/catalog mechanics** are listed only in `kmp-build-logic`.
- **HTTP plumbing** (client, envelope, headers, `safeApiCall`) is listed only in `kmp-network`.
- Every skill is Kotlin Multiplatform. There are no Android-only or iOS-only skills.

## Skills

| Skill | Owns |
| --- | --- |
| **Foundation** | |
| `kmp-mobile-app-template` | approved stack, golden rules, feature checklist, naming, testing requirements, definition of done |
| `kmp-clean-architecture` | dependency rule, layer responsibilities, model types and mapping, use cases, errors across layers |
| `kmp-module-structure` | `:androidApp`/`:composeApp`/`core:*`/`feature:*` modules, allowed dependencies, where code lives |
| `kmp-build-logic` | `build-logic` convention plugins, which plugin per module, version catalog rules, adding a library, environments (dev/qa/prod), release signing, code style + Detekt |
| **Layers** | |
| `kmp-data-layer` | repositories, data sources (`…Impl`, error boundary), request/response models, Room 3, typed DataStore, pagination, token storage |
| `kmp-network` | `core:network`: HttpClient, `BaseResponse` envelope, `safeApiCall`, headers, timeouts/retry/logging, endpoints, connectivity, certificate pinning |
| `kmp-error-handling` | `Result` (`Success`/`Failure`), `Error`, `DataError` (`Network`/`Api`/`Local`), feature errors, helpers, `safeDbCall`, who catches what, error → `UiText` |
| `kmp-di-koin` | Koin annotations + compiler plugin, module classes, platform bindings, starting Koin |
| `kmp-navigation` | Navigation 3, `NavRoute` and the route groups in `core:navigation`, `Navigator`, `NavigationHost`, `<feature>Entries`, shared flow ViewModels |
| `kmp-presentation-mvi` | Contract / ViewModel / Entry / Screen, `MviViewModel`, effects, UI models, `UiText`, loading states, process death |
| `kmp-form-validation` | validation rules and validators (domain), `FormField`, submit-then-live validation, backend field errors |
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
