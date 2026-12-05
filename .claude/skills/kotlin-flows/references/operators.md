# Flow operators: longer examples

Detail for **kotlin-flows** [Search pipeline (MVI)](../SKILL.md#search-pipeline-mvi) and [flowOn placement and threading](../SKILL.md#flowon-placement-and-threading). The rules are in `SKILL.md`; this file holds the longer code. Every class name here is **illustrative**.

## Search pipeline (MVI)

The query lives in state; the ViewModel derives the results from it:

```kotlin
@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)   // debounce, mapLatest
@KoinViewModel
class ArticleSearchViewModel(
    private val searchArticles: SearchArticlesUseCase,          // suspend (query) -> Result<List<Article>, ArticlesError>
) : MviViewModel<ArticleSearchUiState, ArticleSearchUiEvent, Nothing>(ArticleSearchUiState()) {

    init {
        state.map { it.query.trim() }
            .distinctUntilChanged()                              // only real query changes (not other state fields)
            .debounce(300)                                       // wait until typing pauses
            .mapLatest { query ->                                // a newer query cancels the running search
                if (query.isBlank()) Result.Success(emptyList()) else searchArticles(query)
            }
            .onEach { result ->
                result
                    .onSuccess { found -> updateState { copy(results = found.map { it.toUiModel() }, error = null) } }
                    .onFailure { error -> updateState { copy(error = error.toMessage()) } }
            }
            .launchIn(viewModelScope)
    }

    override fun onEvent(event: ArticleSearchUiEvent) = when (event) {
        is ArticleSearchUiEvent.QueryChanged -> updateState { copy(query = event.query) }
    }
}
```

## flowOn: wrong placements

```kotlin
// WRONG — collect is terminal: nothing comes after it, and flowOn can never move collection
flow { emit(fileSystem.read(path) { readByteString() }) }
    .collect { updateUi(it) }
// .flowOn(dispatchers.io) here would not even compile: collect returns Unit

// WRONG — flowOn placed above (before) the operator it was meant to move has no effect on it
flow { emit(fileSystem.read(path) { readByteString() }) }
    .flowOn(dispatchers.io)
    .map(::parseArchive)                                 // runs on the collector's dispatcher (Main): heavy parsing on the UI thread

// WRONG — one flowOn(io) for both: the read is right, but CPU parsing occupies the I/O pool
flow { emit(fileSystem.read(path) { readByteString() }) }
    .map(::parseArchive)
    .flowOn(dispatchers.io)
```
