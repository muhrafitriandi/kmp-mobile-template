# 0024. Use cases only for logic

- Status: Proposed
- Date: 2026-12-19
- Decided by: Phase 38 (Cycle 4, approved by the owner on 2026-12-19); this ADR records it for acceptance
- Supersedes: ADR 0010, point 2 ("A one-line pass-through use case is fine")

## Context and problem statement

ADR 0010 let a use case be a one-line pass-through, so that presentation would depend on domain and never on a repository. Twelve of the sixteen use cases were exactly that: `SetDynamicColorUseCase` called `repository.setDynamicColor(enabled)` and nothing more. Each one is a file, a Koin binding, a constructor parameter and a test that checks that a call reaches the fake, and every new feature started with two of them from the generator. They add nothing a reader can learn from. They also hide the few use cases that hold real logic among many that don't.

The reason ADR 0010 gave doesn't need them. A repository *interface* already lives in the feature's `domain` module, so a ViewModel that injects it still depends only on domain. The data module, which holds the implementation, is out of presentation's reach (the module dependency check, ADR 0015).

## Considered options

| Option | For | Against |
| --- | --- | --- |
| Keep a use case for every call (ADR 0010, point 2) | One shape for every call from a ViewModel | Twelve files of forwarding; tests that test the fake; the generator writes two per feature |
| A ViewModel may call the repository interface when there is no logic, enforced by a rule (chosen) | A use case is a signal that there is logic; less code per feature | Two ways to reach the domain from a ViewModel, decided by one rule |
| Drop use cases altogether | Least code | Validation before saving (`CreateProfileUseCase`) and combining streams (`ObserveArticleFeedUseCase`) would move into ViewModels or repositories, where they don't belong |

## Decision

1. A use case exists **only when it holds logic**: it combines, filters or maps what it reads, validates before it writes, branches, or calls more than one repository or use case.
2. When a ViewModel (or a domain validator, such as `UsernameAvailability`) would only forward a call, it **injects the repository interface** from `domain` and calls it. It never injects a repository implementation: the module dependency check keeps `data` out of presentation.
3. Konsist enforces it: `UseCaseTest.aUseCase_hasLogic_insteadOfOnlyForwardingToARepository` fails for a use case whose `invoke` is one call on one of its dependencies with exactly `invoke`'s own parameters (`PassThrough`, tested by `PassThroughTest`). ADR 0010's other rules (one public `operator fun invoke`, `@Factory`, only in `domain`) still apply to every use case.
4. `scripts/new-feature.sh` writes no use case: its observe and refresh are forwards. The first logic a feature adds comes with its use case. `scripts/new-screen.sh` keeps its create use case, which validates before it saves.
5. A use case that loses its logic is deleted in the same change, and its callers move to the repository.

## Consequences

- Good: twelve use cases, their bindings and their tests are gone. A generated feature has two fewer files and two fewer constructor parameters. A use case now tells the reader there is logic to read.
- Good: ViewModel tests already drive the repository fakes, so they keep checking which repository call each event makes.
- Bad: a ViewModel can mix a use case and a repository (`ArticleListViewModel` observes `ObserveArticleFeedUseCase` and refreshes through `ArticleRepository`). That is the intended result: each call goes the shortest way that keeps the logic in domain.
- Bad: the rule catches the literal forward only. A forward with an extra step that changes nothing (a no-op `map`) passes it, and review catches it.
