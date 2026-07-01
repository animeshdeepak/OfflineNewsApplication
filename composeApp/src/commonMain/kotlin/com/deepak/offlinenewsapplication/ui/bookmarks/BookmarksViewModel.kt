package com.deepak.offlinenewsapplication.ui.bookmarks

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
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class BookmarksViewModel(private val repository: NewsRepository) : ViewModel() {
    // There is no async state to compute here beyond Paging's own load state (handled by
    // LazyPagingItems in the Composable), so uiState is pinned to Content. The sealed type is
    // still defined (see BookmarksUiState) for structural consistency with the other screens.
    val uiState: StateFlow<BookmarksUiState> =
        MutableStateFlow(BookmarksUiState.Content).asStateFlow()

    val pagingDataFlow: Flow<PagingData<ArticleEntity>> =
        Pager(PagingConfig(pageSize = 20)) { repository.bookmarksPagingSource() }.flow.cachedIn(viewModelScope)

    fun setBookmarked(url: String, bookmarked: Boolean) {
        viewModelScope.launch { repository.setBookmarked(url, bookmarked) }
    }
}
