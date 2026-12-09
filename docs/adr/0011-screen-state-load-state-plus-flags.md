# 0011. Screen state: `LoadState` for the main content, flags for secondary work

- Status: Accepted (by the owner, 2026-12-09)
- Date: 2026-12-09

## Context and problem statement

Each screen models loading, empty, error and content with its own booleans and derived properties (`ArticleListUiState.isInitialLoading`, `isEmpty`, `fullScreenError`; `ArticleDetailUiState.notFound`). It then writes its own `when` over them, and its own full-screen message composable (review X-1, X-3). Phase 28 extracts this, so the state model must be decided first.

## Considered options

| Option | Problem |
| --- | --- |
| Per-screen flags (today) | Every screen re-derives the same four states, and the combinations can be invalid (`isRefreshing` with `fullScreenError` and content) |
| One `LoadState<T>` for the whole screen | A refresh over cached content is neither "loading" nor "content". A load-more failure isn't a screen error. Forcing them into one sealed type loses the cached content or the secondary error |
| **Hybrid**: `LoadState<T>` for the main content, flags for secondary work | Chosen |

## Decision

1. `core:presentation` gets:

   ```kotlin
   sealed interface LoadState<out T> {
       data object Loading : LoadState<Nothing>
       data class Content<T>(val value: T) : LoadState<T>
       data object Empty : LoadState<Nothing>
       data class Error(val message: UiText) : LoadState<Nothing>
   }
   ```

   It is `@Immutable`, and it is the **main content** of a screen whose content loads.
2. **Secondary work stays as flags** next to it in the `UiState`: `isRefreshing`, `isLoadingMore`, `isSubmitting`. A failure of secondary work over existing content is a user message (Phase 28 `UserMessageController`), not a `LoadState.Error`.
3. `Empty` is a separate state, because its UI (illustration, call to action) differs from content.
4. Mappers: `Result<T, E>.toLoadState(isEmpty, toMessage)`, plus a `Flow` variant for observed data.
5. `StatefulContent(state, onRetry, …) { value -> }` in `core:presentation` renders the four states with design-system components (shimmer, `EmptyState`, error with retry). Screens render only `Content`.
6. A screen with no loading phase (a form, settings) doesn't use `LoadState`.

## Consequences

- Good: every screen's loading, empty and error UI is the same, and written once.
- Good: invalid combinations of the main state can't be expressed. Secondary flags can't wipe cached content.
- Bad: two concepts (a `LoadState` and flags) instead of one. The skill explains which is which, with the articles list as the example.
