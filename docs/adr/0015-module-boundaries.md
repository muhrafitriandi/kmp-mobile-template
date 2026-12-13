# 0015. Module boundaries: three trade-offs kept, each fenced in

- Status: Accepted (by the owner, 2026-12-09)
- Date: 2026-12-09

## Context and problem statement

Three places in `core` name features (review S-1, R-1, C-1):
- feature entities and DAOs in `core:database`;
- feature routes in `core:navigation`;
- a feature qualifier in `core:common`.

The template also has no `core:data` / `core:domain`. Each was re-checked against two tests: adding a feature, and removing one (a sample, ADR 0013).

## Decision

| Trade-off | Decision | Why | Fence |
| --- | --- | --- | --- |
| Feature entities and DAOs in `core:database` | **Keep** | Room needs one `@Database` class that lists every entity, so one database file holds every table: migrations are versioned once, and transactions can span features. A database per feature gives N files, N migration histories and no shared transaction. A feature database module that `core:database` depends on inverts the dependency rule | Each feature's tables are in its own package (`core.database.<feature>`). Konsist: only that feature's `data` module imports the package. Removing a feature means deleting the package and adding a migration that drops its tables, which `remove-samples.sh` does |
| Feature routes in `core:navigation` | **Keep** | A feature navigates to another through a route, never through a dependency on the other feature. Routes must therefore live below both. They are small `@Serializable` data, with no behavior | One file per feature (`route/<Feature>Route.kt`), one `subclassesOfSealed` line each. Konsist: nothing in `core:navigation` imports a feature |
| `KoinQualifiers.APP_SETTINGS_STORE` in `core:common` | **Change** (Phase 27) | Only `settings` uses it, so it is a core constant that names a feature | `KeyValueStore<T>` (Phase 27) was meant to bind each store by its type with no qualifier. **Corrected in KMP-2909:** Koin ignores type arguments, so each store is `@Named` by its own file constant, which lives in the feature. Feature qualifiers live in the feature |
| No `core:data` / `core:domain` | **Keep** | Shared business code goes in `domain:<name>` / `data:<name>` modules when two features need it (kmp-module-structure). A catch-all core domain becomes a dumping ground | The dependency check already allows `domain:`/`data:` modules |

## Consequences

- Good: adding or removing a feature touches core only in the two fenced places, each one package or one file.
- Good: the Konsist rules make the fences checks, not conventions.
- Bad: core still lists feature tables and routes. The removal script and its CI run keep that cheap.
