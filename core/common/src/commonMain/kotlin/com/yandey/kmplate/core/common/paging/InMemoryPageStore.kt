package com.yandey.kmplate.core.common.paging

import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** The store of [Pager.online]. An item the server moved to a later page, because a new one was published, stays where it is. */
internal class InMemoryPageStore<Key : Any, Item>(private val itemKey: (Item) -> Any) : LocalPageStore<Key, Item> {
    private data class Pages<Key : Any, Item>(
        val items: List<Item>,
        val state: PageState<Key>?,
    )

    private val pages = MutableStateFlow(Pages<Key, Item>(emptyList(), state = null))

    override fun observeItems(): Flow<List<Item>> = pages.map { it.items }

    override fun observePageState(): Flow<PageState<Key>?> = pages.map { it.state }

    override suspend fun pageState(): Result<PageState<Key>?, DataError.Local> = Result.Success(pages.value.state)

    override suspend fun replaceAll(items: List<Item>, state: PageState<Key>): EmptyResult<DataError.Local> = store(items, state)

    override suspend fun append(items: List<Item>, state: PageState<Key>): EmptyResult<DataError.Local> = store(pages.value.items + items, state)

    private fun store(items: List<Item>, state: PageState<Key>): EmptyResult<DataError.Local> {
        pages.value = Pages(items.distinctBy(itemKey), state)
        return Result.Success(Unit)
    }
}