package com.deepak.offlinenewsapplication.ui.articledetail

import com.deepak.offlinenewsapplication.data.local.ArticleEntity

sealed interface ArticleDetailUiState {
    data object Loading : ArticleDetailUiState
    data class Content(val article: ArticleEntity) : ArticleDetailUiState

    // OfflineWithCache is part of this screen's state shape for structural consistency with
    // Feed/Search (a stated project requirement), but is never actually emitted here: Detail has
    // no network call of its own — the article always already exists in Room by the time this
    // screen opens (it was navigated to from Feed/Search/Bookmarks, all of which already cached it).
    data class OfflineWithCache(val article: ArticleEntity, val message: String) : ArticleDetailUiState
    data class Error(val message: String) : ArticleDetailUiState // e.g. row was purged/never existed
}
