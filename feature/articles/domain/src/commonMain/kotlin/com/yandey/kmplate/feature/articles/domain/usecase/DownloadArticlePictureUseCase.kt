package com.yandey.kmplate.feature.articles.domain.usecase

import com.yandey.kmplate.core.common.file.LocalFile
import com.yandey.kmplate.core.common.result.Result
import com.yandey.kmplate.feature.articles.domain.model.ArticlesError
import com.yandey.kmplate.feature.articles.domain.repository.ArticleRepository
import org.koin.core.annotation.Factory

/** Downloads an article's picture to a file the user can open or share. Cancelling the coroutine stops it. */
@Factory
class DownloadArticlePictureUseCase(private val repository: ArticleRepository) {
    suspend operator fun invoke(imageUrl: String, onProgress: (Float) -> Unit): Result<LocalFile, ArticlesError> = repository.downloadPicture(imageUrl, onProgress)
}