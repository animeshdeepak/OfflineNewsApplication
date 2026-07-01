package com.deepak.offlinenewsapplication.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.deepak.offlinenewsapplication.data.local.ArticleEntity
import com.deepak.offlinenewsapplication.data.repository.NewsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SearchViewModel(private val repository: NewsRepository) : ViewModel() {
    private val query = MutableStateFlow("")
    private val isRefreshing = MutableStateFlow(false)
    private val refreshError = MutableStateFlow<String?>(null)

    val queryState: StateFlow<String> = query
    val isRefreshingState: StateFlow<Boolean> = isRefreshing

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<SearchUiState> =
        combine(query, isRefreshing, refreshError) { q, refreshing, error -> Triple(q, refreshing, error) }
            .flatMapLatest { (q, refreshing, error) ->
                if (q.isBlank()) {
                    flowOf(SearchUiState.Idle)
                } else {
                    repository.hasSearchCache(q).map { hasCache ->
                        when {
                            refreshing && !hasCache -> SearchUiState.Loading
                            error != null && !hasCache -> SearchUiState.Error(error)
                            error != null && hasCache -> SearchUiState.OfflineWithCache(error)
                            else -> SearchUiState.Content
                        }
                    }
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUiState.Idle)

    @OptIn(ExperimentalCoroutinesApi::class)
    val pagingDataFlow: Flow<PagingData<ArticleEntity>> =
        query.flatMapLatest { q ->
            if (q.isBlank()) flowOf(PagingData.empty())
            else Pager(PagingConfig(pageSize = 20)) { repository.searchPagingSource(q) }.flow
        }.cachedIn(viewModelScope)

    fun onQueryChange(newQuery: String) {
        query.value = newQuery
    }

    fun submitSearch() {
        val q = query.value
        if (q.isBlank()) return
        viewModelScope.launch {
            isRefreshing.value = true
            try {
                repository.refreshSearch(q)
                refreshError.value = null
            } catch (e: Exception) {
                refreshError.value = e.message ?: "Unable to search"
            } finally {
                isRefreshing.value = false
            }
        }
    }

    fun setBookmarked(url: String, bookmarked: Boolean) {
        viewModelScope.launch { repository.setBookmarked(url, bookmarked) }
    }
}
