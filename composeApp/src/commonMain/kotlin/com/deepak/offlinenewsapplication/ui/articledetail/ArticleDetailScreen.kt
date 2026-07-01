package com.deepak.offlinenewsapplication.ui.articledetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.deepak.offlinenewsapplication.data.local.ArticleEntity
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArticleDetailScreen(
    url: String,
    onBack: () -> Unit,
    viewModel: ArticleDetailViewModel = koinViewModel<ArticleDetailViewModel> { parametersOf(url) },
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Article") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Text("←")
                    }
                },
            )
        },
    ) { paddingValues ->
        when (val state = uiState) {
            is ArticleDetailUiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(paddingValues),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }

            is ArticleDetailUiState.Error -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(paddingValues),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(state.message)
                }
            }

            is ArticleDetailUiState.Content -> {
                ArticleDetailContent(
                    article = state.article,
                    onBookmarkToggle = { viewModel.setBookmarked(!state.article.isBookmarked) },
                    modifier = Modifier.fillMaxSize().padding(paddingValues),
                )
            }

            is ArticleDetailUiState.OfflineWithCache -> {
                ArticleDetailContent(
                    article = state.article,
                    onBookmarkToggle = { viewModel.setBookmarked(!state.article.isBookmarked) },
                    modifier = Modifier.fillMaxSize().padding(paddingValues),
                )
            }
        }
    }
}

@Composable
private fun ArticleDetailContent(
    article: ArticleEntity,
    onBookmarkToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (!article.urlToImage.isNullOrBlank()) {
            AsyncImage(
                model = article.urlToImage,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(200.dp),
            )
        }

        Text(
            text = article.title,
            style = MaterialTheme.typography.headlineSmall,
        )

        val sourceAndAuthor = listOfNotNull(
            article.sourceName?.takeIf { it.isNotBlank() },
            article.author?.takeIf { it.isNotBlank() },
        ).joinToString(" · ")
        if (sourceAndAuthor.isNotBlank()) {
            Text(
                text = sourceAndAuthor,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        IconButton(onClick = onBookmarkToggle) {
            Text(if (article.isBookmarked) "★" else "☆") // filled vs outline star as bookmark indicator
        }

        if (!article.description.isNullOrBlank()) {
            Text(
                text = article.description,
                style = MaterialTheme.typography.bodyLarge,
            )
        }

        if (!article.content.isNullOrBlank()) {
            Text(
                text = "Preview",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = article.content,
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        Button(
            onClick = {
                // TODO: open article.url in an external browser (platform-specific URL launcher, added in a later phase)
            },
        ) {
            Text("Read full article →")
        }
    }
}
