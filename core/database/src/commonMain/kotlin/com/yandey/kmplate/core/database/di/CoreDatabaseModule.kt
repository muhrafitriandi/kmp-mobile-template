package com.yandey.kmplate.core.database.di

import com.yandey.kmplate.core.database.AppDatabase
import com.yandey.kmplate.core.database.articles.ArticleDao
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single

/** The one `AppDatabase` (built in androidMain / iosMain) and its DAOs, one provider per DAO. */
@Module
@ComponentScan("com.yandey.kmplate.core.database")
@Configuration
public class CoreDatabaseModule {
    // sample:start articles
    /** The articles feature's DAO. */
    @Single
    public fun articleDao(database: AppDatabase): ArticleDao = database.articleDao()
    // sample:end
}