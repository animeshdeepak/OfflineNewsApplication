package com.deepak.offlinenewsapplication.data.local

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
abstract class ArticleDao {

    @Upsert
    abstract suspend fun upsertAll(articles: List<ArticleEntity>)

    @Query("SELECT * FROM articles WHERE url IN (:urls)")
    abstract suspend fun getByUrls(urls: List<String>): List<ArticleEntity>

    @Query("UPDATE articles SET feedPosition = NULL WHERE feedPosition IS NOT NULL")
    abstract suspend fun clearFeedPositions()

    @Transaction
    open suspend fun replaceFeed(articles: List<ArticleEntity>) {
        clearFeedPositions()
        upsertAll(articles)
    }

    @Query("UPDATE articles SET searchPosition = NULL, searchQuery = NULL WHERE searchQuery IS NOT NULL")
    abstract suspend fun clearSearchPositions()

    @Transaction
    open suspend fun replaceSearch(articles: List<ArticleEntity>) {
        clearSearchPositions()
        upsertAll(articles)
    }

    @Query("UPDATE articles SET isBookmarked = :bookmarked, bookmarkedAt = :bookmarkedAt WHERE url = :url")
    abstract suspend fun setBookmarked(url: String, bookmarked: Boolean, bookmarkedAt: Long?)

    @Query("DELETE FROM articles WHERE isBookmarked = 0 AND feedPosition IS NULL AND searchQuery IS NULL")
    abstract suspend fun purgeOrphans(): Int

    @Query("SELECT * FROM articles WHERE feedPosition IS NOT NULL ORDER BY feedPosition ASC")
    abstract fun pagingSourceFeed(): PagingSource<Int, ArticleEntity>

    @Query("SELECT * FROM articles WHERE searchQuery = :query AND searchPosition IS NOT NULL ORDER BY searchPosition ASC")
    abstract fun pagingSourceSearch(query: String): PagingSource<Int, ArticleEntity>

    @Query("SELECT * FROM articles WHERE isBookmarked = 1 ORDER BY bookmarkedAt DESC")
    abstract fun pagingSourceBookmarks(): PagingSource<Int, ArticleEntity>

    @Query("SELECT * FROM articles WHERE url = :url LIMIT 1")
    abstract fun observeArticle(url: String): Flow<ArticleEntity?>

    @Query("SELECT EXISTS(SELECT 1 FROM articles WHERE feedPosition IS NOT NULL)")
    abstract fun hasFeedCache(): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM articles WHERE searchQuery = :query AND searchPosition IS NOT NULL)")
    abstract fun hasSearchCache(query: String): Flow<Boolean>
}
