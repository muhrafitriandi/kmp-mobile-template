package com.yandey.kmplate.feature.articles.data.local

import com.yandey.kmplate.core.common.paging.LocalPageStore
import com.yandey.kmplate.core.common.paging.PageState
import com.yandey.kmplate.core.common.result.DataError
import com.yandey.kmplate.core.common.result.EmptyResult
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.core.common.result.map
import com.yandey.kmplate.core.database.articles.ArticleEntity
import com.yandey.kmplate.feature.articles.data.mapper.toEntity
import com.yandey.kmplate.feature.articles.data.mapper.toPageState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class ArticleLocalPageStore(private val local: ArticleLocalDataSource) : LocalPageStore<Int, ArticleEntity> {
    override fun observePageState(): Flow<PageState<Int>?> = local.observePageState().map { it?.toPageState() }

    override suspend fun pageState(): Result<PageState<Int>?, DataError.Local> = local.pageState().map { it?.toPageState() }

    override suspend fun replaceAll(items: List<ArticleEntity>, state: PageState<Int>): EmptyResult<DataError.Local> = local.replaceAll(items, state.toEntity())

    override suspend fun append(items: List<ArticleEntity>, state: PageState<Int>): EmptyResult<DataError.Local> = local.appendPage(items, state.toEntity())
}