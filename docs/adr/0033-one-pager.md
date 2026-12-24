# 0033. One pager for online and offline-first lists

- Status: Proposed
- Date: 2026-12-24
- Decided by: KMP-4504 in `docs/ROADMAP.md` (owner-approved 2026-12-24)
- Builds on: [ADR 0011](0011-screen-state-load-state-plus-flags.md) (screen state)

## Context and problem statement

`OfflineFirstPager` paged a list through Room. It had no counterpart for a list that isn't stored, and each ViewModel wrote its own refresh, load-more and error handling around it (about 40 lines, with rules that took several fixes to get right). An example of an online list (#253) needed a second pager, created in the ViewModel. A developer had to learn two shapes for one thing, and changing a list from one to the other meant rewriting its ViewModel.

## Considered options

1. **Two pagers**, one per case, each with its own ViewModel code.
2. **AndroidX Paging 3.** Known to Android developers, and it can drop far-away pages of a very long list. It now has stable iOS artifacts (3.5) and a Room 3 integration, so the reason we once rejected it is gone. But its states and errors are its own (`LoadState.Error(Throwable)`, `LazyPagingItems` collected in the UI). Our typed errors (`Result`, ADR 0011's state) would have to be wrapped into exceptions and back, and a screen's state would live in two places.
3. **One pager of our own**, where only the place pages are kept differs.

## Decision

Option 3.

1. **`Pager<Item, E>`** (`core:common`) is the observed pages plus `refresh`, `refreshIfStale` and `loadNextPage`. `Pager.offlineFirst` keeps pages in the feature's `LocalPageStore`; `Pager.online` keeps them in memory. One class runs both, so the ordering rules exist once.
2. **The repository chooses.** Its interface returns a `Pager` of domain models with the feature's error, so no other layer knows which kind it is.
3. **`bindPager`** (`core:presentation`) connects a pager to a ViewModel's state (`PagingState`) and holds the refresh, load-more and error rules.
4. **An online pager belongs to one screen.** The repository makes a new one per call, so its pages are freed with the ViewModel.

## Consequences

- Good: a developer picks online or offline-first in one place, and can change it later without touching the ViewModel or the screen.
- Good: a paged screen's ViewModel has no paging logic of its own.
- Bad: a small API of our own to learn, instead of the one Android developers know.
- Bad: every loaded item stays in memory. Look at Paging 3 again when a list grows to many thousands of items.
- Neutral: a domain interface returns a type with behavior (`Pager`), not only a `Flow` and `suspend` functions. It lives in `core:common`, which the domain may use.
