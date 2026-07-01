package com.deepak.offlinenewsapplication.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "articles",
    indices = [Index("feedPosition"), Index("searchQuery", "searchPosition")],
)
data class ArticleEntity(
    @PrimaryKey val url: String, // NewsAPI has no stable numeric id; url is the natural key
    val sourceName: String?,
    val author: String?,
    val title: String,
    val description: String?,
    val urlToImage: String?,
    val publishedAt: String?,
    val content: String?,
    val isBookmarked: Boolean = false,
    val bookmarkedAt: Long? = null,
    val feedPosition: Int? = null, // non-null only while in current top-headlines result set
    val searchQuery: String? = null,
    val searchPosition: Int? = null, // non-null only for the most recent search
)
