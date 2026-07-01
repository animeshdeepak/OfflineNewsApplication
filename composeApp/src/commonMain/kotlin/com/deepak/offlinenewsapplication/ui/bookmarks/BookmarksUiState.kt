package com.deepak.offlinenewsapplication.ui.bookmarks

// Bookmarks has no network refresh (bookmarked articles are already fully local) — so unlike
// Feed/Search/ArticleDetail's 4-variant Loading/Content/OfflineWithCache/Error shape, this screen
// only needs Loading (initial paging load) vs Content (the list, possibly empty).
sealed interface BookmarksUiState {
    data object Loading : BookmarksUiState
    data object Content : BookmarksUiState
}
