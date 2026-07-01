package com.deepak.offlinenewsapplication.ui.bookmarks

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.compose.collectAsLazyPagingItems
import com.deepak.offlinenewsapplication.data.local.ArticleEntity
import com.deepak.offlinenewsapplication.ui.components.ArticleListItem
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarksScreen(
    onArticleClick: (String) -> Unit,
    viewModel: BookmarksViewModel = koinViewModel(),
) {
    val articles = viewModel.pagingDataFlow.collectAsLazyPagingItems()

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Bookmarks") })
        },
    ) { paddingValues ->
        if (articles.itemCount == 0) {
            // An empty bookmarks list genuinely means something different from "no results for
            // this query" (Feed/Search), so it gets its own message here rather than a new
            // sealed state variant — this is a Composable-level empty-list check only.
            Box(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                contentAlignment = Alignment.Center,
            ) {
                Text("No bookmarked articles yet")
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                contentPadding = PaddingValues(vertical = 8.dp),
            ) {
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
