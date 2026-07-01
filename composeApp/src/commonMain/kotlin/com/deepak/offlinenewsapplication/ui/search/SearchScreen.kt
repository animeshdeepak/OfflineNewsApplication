package com.deepak.offlinenewsapplication.ui.search

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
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
fun SearchScreen(
    onArticleClick: (String) -> Unit,
    onBack: () -> Unit,
    viewModel: SearchViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val query by viewModel.queryState.collectAsState()
    val isRefreshing by viewModel.isRefreshingState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { viewModel.onQueryChange(it) },
                        placeholder = { Text("Search news") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { viewModel.submitSearch() }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Text("<")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.submitSearch() }) {
                        Text("Go")
                    }
                },
            )
        },
    ) { paddingValues ->
        when (val state = uiState) {
            is SearchUiState.Idle -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(paddingValues),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Search for news")
                }
            }

            is SearchUiState.Loading -> FullScreenLoading(modifier = Modifier.padding(paddingValues))

            is SearchUiState.Error -> ErrorView(
                message = state.message,
                onRetry = { viewModel.submitSearch() },
                modifier = Modifier.padding(paddingValues),
            )

            is SearchUiState.Content, is SearchUiState.OfflineWithCache -> {
                val articles = viewModel.pagingDataFlow.collectAsLazyPagingItems()
                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = { viewModel.submitSearch() },
                    modifier = Modifier.fillMaxSize().padding(paddingValues),
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (state is SearchUiState.OfflineWithCache) {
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
