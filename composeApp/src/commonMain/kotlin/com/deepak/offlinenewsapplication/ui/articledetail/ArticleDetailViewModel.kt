package com.deepak.offlinenewsapplication.ui.articledetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.deepak.offlinenewsapplication.data.repository.NewsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ArticleDetailViewModel(
    private val url: String,
    private val repository: NewsRepository,
) : ViewModel() {

    val uiState: StateFlow<ArticleDetailUiState> =
        repository.observeArticle(url)
            .map { article ->
                if (article == null) ArticleDetailUiState.Error("Article not found")
                else ArticleDetailUiState.Content(article)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ArticleDetailUiState.Loading)

    fun setBookmarked(bookmarked: Boolean) {
        viewModelScope.launch { repository.setBookmarked(url, bookmarked) }
    }
}
