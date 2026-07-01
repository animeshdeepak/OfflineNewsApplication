package com.deepak.offlinenewsapplication.data.repository

import androidx.paging.PagingSource
import com.deepak.offlinenewsapplication.data.local.ArticleEntity
import kotlinx.coroutines.flow.Flow

interface NewsRepository {
    suspend fun refreshFeed()
    suspend fun refreshSearch(query: String)
    suspend fun setBookmarked(url: String, bookmarked: Boolean)

    fun feedPagingSource(): PagingSource<Int, ArticleEntity>
    fun searchPagingSource(query: String): PagingSource<Int, ArticleEntity>
    fun bookmarksPagingSource(): PagingSource<Int, ArticleEntity>

    fun observeArticle(url: String): Flow<ArticleEntity?>
    fun hasFeedCache(): Flow<Boolean>
    fun hasSearchCache(query: String): Flow<Boolean>
}
