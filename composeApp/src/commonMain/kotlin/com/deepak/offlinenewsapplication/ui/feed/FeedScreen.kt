package com.deepak.offlinenewsapplication.ui.feed

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.compose.collectAsLazyPagingItems
import com.deepak.offlinenewsapplication.data.local.ArticleEntity
import com.deepak.offlinenewsapplication.ui.components.ArticleListItem
import com.deepak.offlinenewsapplication.ui.components.ErrorView
import com.deepak.offlinenewsapplication.ui.components.FullScreenLoading
import com.deepak.offlinenewsapplication.ui.components.OfflineBanner
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    onArticleClick: (String) -> Unit,
    onSearchClick: () -> Unit,
    viewModel: FeedViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val isRefreshing by viewModel.isRefreshingState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Feed") },
                actions = {
                    IconButton(onClick = onSearchClick) {
                        Text("🔍")
                    }
                },
            )
        },
    ) { paddingValues ->
        when (val state = uiState) {
            is FeedUiState.Loading -> FullScreenLoading(modifier = Modifier.padding(paddingValues))

            is FeedUiState.Error -> ErrorView(
                message = state.message,
                onRetry = { viewModel.refresh() },
                modifier = Modifier.padding(paddingValues),
            )

            is FeedUiState.Content, is FeedUiState.OfflineWithCache -> {
                val articles = viewModel.pagingDataFlow.collectAsLazyPagingItems()
                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = { viewModel.refresh() },
                    modifier = Modifier.fillMaxSize().padding(paddingValues),
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (state is FeedUiState.OfflineWithCache) {
                            OfflineBanner(message = state.message)
                        }
                        LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
                            items(count = articles.itemCount) { index ->
                                val article: ArticleEntity? = articles[index]
                                if (article != null) {
                                    ArticleListItem(
                                        article = article,
                                        onClick = { onArticleClick(article.url) },
                                        onBookmarkToggle = {
                                            viewModel.setBookmarked(article.url, !article.isBookmarked)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
