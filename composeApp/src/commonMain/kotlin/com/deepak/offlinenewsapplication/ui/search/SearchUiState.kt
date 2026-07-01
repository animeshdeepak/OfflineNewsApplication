package com.deepak.offlinenewsapplication.ui.search

sealed interface SearchUiState {
    data object Idle : SearchUiState                                  // no query submitted yet
    data object Loading : SearchUiState                                // search in flight, no cache yet for this query
    data object Content : SearchUiState                                // cache present for this query, no error
    data class OfflineWithCache(val message: String) : SearchUiState   // refresh failed, cache exists for this query
    data class Error(val message: String) : SearchUiState              // refresh failed, nothing cached for this query
}
