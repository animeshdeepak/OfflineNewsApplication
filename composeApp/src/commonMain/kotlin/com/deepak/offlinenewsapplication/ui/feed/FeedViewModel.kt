package com.deepak.offlinenewsapplication.ui.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.deepak.offlinenewsapplication.data.local.ArticleEntity
import com.deepak.offlinenewsapplication.data.repository.NewsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FeedViewModel(private val repository: NewsRepository) : ViewModel() {
    private val isRefreshing = MutableStateFlow(false)
    private val refreshError = MutableStateFlow<String?>(null)

    val isRefreshingState: StateFlow<Boolean> = isRefreshing

    val uiState: StateFlow<FeedUiState> =
        combine(isRefreshing, refreshError, repository.hasFeedCache()) { refreshing, error, hasCache ->
            when {
                refreshing && !hasCache -> FeedUiState.Loading
                error != null && !hasCache -> FeedUiState.Error(error)
                error != null && hasCache -> FeedUiState.OfflineWithCache(error)
                else -> FeedUiState.Content
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FeedUiState.Loading)

    val pagingDataFlow: Flow<PagingData<ArticleEntity>> =
        Pager(PagingConfig(pageSize = 20)) { repository.feedPagingSource() }.flow.cachedIn(viewModelScope)

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            isRefreshing.value = true
            try {
                repository.refreshFeed()
                refreshError.value = null
            } catch (e: Exception) {
                refreshError.value = e.message ?: "Unable to refresh"
            } finally {
                isRefreshing.value = false
            }
        }
    }

    fun setBookmarked(url: String, bookmarked: Boolean) {
        viewModelScope.launch { repository.setBookmarked(url, bookmarked) }
    }
}
