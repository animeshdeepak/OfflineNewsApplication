package com.deepak.offlinenewsapplication.ui.navigation

import kotlinx.serialization.Serializable

sealed interface Destination {
    @Serializable
    data object Feed : Destination

    @Serializable
    data object Search : Destination

    @Serializable
    data object Bookmarks : Destination

    @Serializable
    data class ArticleDetail(val url: String) : Destination
}
