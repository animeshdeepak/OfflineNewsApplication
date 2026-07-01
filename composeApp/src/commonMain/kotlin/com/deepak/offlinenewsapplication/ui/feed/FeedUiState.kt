package com.deepak.offlinenewsapplication.ui.feed

sealed interface FeedUiState {
    data object Loading : FeedUiState                              // first-ever refresh in flight, no cache yet
    data object Content : FeedUiState                               // cache present, no error
    data class OfflineWithCache(val message: String) : FeedUiState  // refresh failed, cache exists — show stale list + banner
    data class Error(val message: String) : FeedUiState             // refresh failed, nothing cached
}
