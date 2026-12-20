# 0025. Koin: one module class per Gradle module, and a class for each member of a list

- Status: Proposed
- Date: 2026-12-20
- Decided by: the owner on 2026-12-20, reviewing KMP-4102 (Phase 41); this ADR records it for acceptance
- Amends: ADR 0023 (how a preload is declared); ADR 0009, decision 1 (the Koin compiler plugin moves to 1.2.4)

## Context and problem statement

Each Gradle module that binds something has a class for Koin, `@Module @ComponentScan("<its package>") @Configuration class ArticlesDataModule`, in its `di` package. Most are empty: they exist so the compiler plugin scans the module's package. Phase 41 asked whether they are needed and whether the package strings can go.

An experiment on this codebase (PR #199) replaced them with one `AppModule` that scans the root package and public top-level binding functions. The compile-time check passed. The runtime graph test then found what it could not see, all silent and all making a `List<T>` shorter:

| Case (Koin compiler plugin 1.2.4) | Result |
| --- | --- |
| An `internal` top-level binding function in another module | skipped, no error |
| `binds = […]` on a top-level function of another module | dropped: the X-Client-Id and X-Device-Info providers vanished from `List<HeaderProvider>` |
| Two binding functions with the same return type, anywhere in the app | one key: the second replaces the first. `articlesRefreshTask()` and `demoCleanupTask()` both returned `PeriodicTask`, and only `demo.cleanup` was scheduled |
| A `@Single` class | its own key, bound to its interfaces, even when `internal` |

The third case is not about the layout: Koin's registry is global by type and qualifier, so the per-module classes had the same collision (the "two unnamed `PeriodicTask` bindings" CI leftover in the roadmap). Inside a module class, `binds` on a member function and `internal` classes work.

The owner weighed both and chose the module classes: they are how Koin is designed to be used, each module registers its own classes, and a module class keeps its binding functions out of the public API.

## Decision

1. **One `@Module @ComponentScan("<package>") @Configuration` class per Gradle module that binds something**, in its `di` package (`<Feature><Layer>Module`, `Core<Name>Module`), scanning exactly the module's package. `:composeApp`'s `AppModule` scans its own packages by name, never the root package (that would register every module's classes a second time). The generators write the class; `rename-template.sh` rewrites the package strings.
2. **A binding that needs a function** (a library type, a value built from config, a DAO) is a member function of that class.
3. **A member of a list is a class of its own**, never a function: each `HeaderProvider` (`@Single class ClientIdHeaderProvider(config: NetworkConfig)`), `PeriodicTask` (`@Single internal class ArticlesRefreshTask : PeriodicTask by PeriodicTask(…)`; `PeriodicTask` is an interface), `Preload` and `BackgroundTaskHandler`.
4. **A binding of a generic type is a class of its own**, because Koin keys by class without type arguments. Each DataStore file is `@Single internal class <Noun>Store(factory) : KeyValueStore<…> by factory.create(…)`, and a preloaded one is a `PreloadedKeyValueStore<…>` built with `createPreloaded`, its own `Preload` (since KMP-4201). No `@Named` string is needed; `KeyValueStoreFactory` and `Preload` are interfaces so a class can delegate to them.
5. **The Koin compiler plugin is 1.2.4**, now that the runtime graph test covers it. A plugin upgrade needs that test green on a device and on the simulator, not just a compile.
6. **Guards.**
   - Konsist `KoinBindingsTest`: a module class lives in a `di` package and scans that module's package; `:composeApp` scans only its own packages, and every one of them that binds something; every Gradle module that binds something has a module class; no binding function returns a generic type, a type collected as a list, or a type another function returns; a store is a class, and no constructor takes a `KeyValueStore<…>`; what each binding function provides is resolved by the runtime graph test.
   - The runtime graph test `KoinGraphContractTest` (`:composeApp` `commonTest`, run by `KoinGraphTest` on the Android device and the iOS simulator) starts the real graph, resolves what every binding function provides, names every declared periodic task and counts the header providers.

## Consequences

- Good: each module registers its own classes; binding functions stay members of a class and out of the module's API; `internal` classes keep working.
- Good: both declared periodic tasks reach `BackgroundWork`, and every header provider reaches the client. Before, one task most likely never ran (not checked on the old build).
- Good: no string qualifiers left for stores and preloads.
- Good: the graph is checked at compile time and, for what that check can't see, at runtime.
- Bad: a package string per module class. A typo is caught by Konsist, not the compiler.
- Bad: one mostly empty class per module; the generators write it.
- Bad: `TaskQueueScheduler` is `open` so iOS can bind it as a class with its id generator.
