package com.deepak.offlinenewsapplication.data.repository

import androidx.paging.PagingSource
import com.deepak.offlinenewsapplication.data.local.ArticleDao
import com.deepak.offlinenewsapplication.data.local.ArticleEntity
import com.deepak.offlinenewsapplication.data.remote.NewsApiService
import com.deepak.offlinenewsapplication.data.remote.dto.ArticleDto
import kotlin.time.Clock
import kotlinx.coroutines.flow.Flow

class NewsRepositoryImpl(
    private val api: NewsApiService,
    private val dao: ArticleDao,
) : NewsRepository {

    override suspend fun refreshFeed() {
        val dtos = api.getTopHeadlines().articles
        val existing = dao.getByUrls(dtos.map { it.url }).associateBy { it.url }
        val entities = dtos.mapIndexed { index, dto ->
            val prior = existing[dto.url]
            dto.toEntity(
                feedPosition = index,
                searchQuery = prior?.searchQuery,
                searchPosition = prior?.searchPosition,
                isBookmarked = prior?.isBookmarked ?: false,
                bookmarkedAt = prior?.bookmarkedAt,
            )
        }
        dao.replaceFeed(entities)
        dao.purgeOrphans()
    }

    override suspend fun refreshSearch(query: String) {
        val dtos = api.searchEverything(query).articles
        val existing = dao.getByUrls(dtos.map { it.url }).associateBy { it.url }
        val entities = dtos.mapIndexed { index, dto ->
            val prior = existing[dto.url]
            dto.toEntity(
                feedPosition = prior?.feedPosition,
                searchQuery = query,
                searchPosition = index,
                isBookmarked = prior?.isBookmarked ?: false,
                bookmarkedAt = prior?.bookmarkedAt,
            )
        }
        dao.replaceSearch(entities)
        dao.purgeOrphans()
    }

    override suspend fun setBookmarked(url: String, bookmarked: Boolean) {
        dao.setBookmarked(
            url = url,
            bookmarked = bookmarked,
            bookmarkedAt = if (bookmarked) Clock.System.now().toEpochMilliseconds() else null,
        )
    }

    override fun feedPagingSource(): PagingSource<Int, ArticleEntity> = dao.pagingSourceFeed()

    override fun searchPagingSource(query: String): PagingSource<Int, ArticleEntity> =
        dao.pagingSourceSearch(query)

    override fun bookmarksPagingSource(): PagingSource<Int, ArticleEntity> = dao.pagingSourceBookmarks()

    override fun observeArticle(url: String): Flow<ArticleEntity?> = dao.observeArticle(url)

    override fun hasFeedCache(): Flow<Boolean> = dao.hasFeedCache()

    override fun hasSearchCache(query: String): Flow<Boolean> = dao.hasSearchCache(query)
}

private fun ArticleDto.toEntity(
    feedPosition: Int? = null,
    searchQuery: String? = null,
    searchPosition: Int? = null,
    isBookmarked: Boolean = false,
    bookmarkedAt: Long? = null,
) = ArticleEntity(
    url = url,
    sourceName = source?.name,
    author = author,
    title = title,
    description = description,
    urlToImage = urlToImage,
    publishedAt = publishedAt,
    content = content,
    isBookmarked = isBookmarked,
    bookmarkedAt = bookmarkedAt,
    feedPosition = feedPosition,
    searchQuery = searchQuery,
    searchPosition = searchPosition,
)
