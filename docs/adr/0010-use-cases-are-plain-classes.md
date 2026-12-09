# 0010. Use cases are plain classes

- Status: Proposed (the owner decided the direction on 2026-12-09)
- Date: 2026-12-09

## Context and problem statement

Every use case today is a plain `@Factory` class with one `operator fun invoke` (`RefreshArticlesUseCase`, `SetThemePreferenceUseCase`). A common alternative is a family of base interfaces (`UseCase<P, R>`, `SuspendUseCase<P, R>`, `FlowUseCase<P, R>`), sometimes with an abstract base class that switches dispatcher or catches errors. The foundation review (F-5) asked whether the template should adopt one.

## Considered options

| Option | For | Against |
| --- | --- | --- |
| Plain classes, one `operator fun invoke` (today) | Named and default arguments (`invoke(onlyIfStale = false)`), any return type (`Flow`, `EmptyResult`, plain value), nothing to learn | The uniform shape is only a convention |
| Base interfaces | A uniform shape the compiler checks | A family of 4–6 types to cover sync/suspend/Flow × with/without params; a `Params` class per use case; named and default arguments are lost; the cross-cutting hook they offer isn't needed (below) |
| Abstract base class with a hook (dispatcher switch, error catching) | One place for a cross-cutting rule | Repositories already own dispatchers (Room's query context, `safeApiCall`), the data layer already maps errors, and use cases are never mocked (fakes sit at the repository) |

## Decision

1. Use cases stay **plain classes**: `<Verb><Noun>UseCase`, `@Factory`, one public `operator fun invoke`, in the feature's `domain` module. They depend on repository interfaces and other use cases only.
2. A one-line pass-through use case is fine. It keeps presentation depending on domain, never on a repository.
3. The shape is enforced by Konsist (Phase 27): one public `invoke`, `@Factory`, only in `domain`, no repository implementation imported.
4. If a real cross-cutting need appears (for example, timing every use case), the fallback is **one** abstract class for that one concern, through a new ADR. It is never a family of interfaces.

## Consequences

- Good: use cases read like functions and keep Kotlin's argument features. Nothing new to learn.
- Good: the Konsist rule keeps the shape uniform without types.
- Bad: no single type to search for. The naming rule and the Konsist rule replace it.
