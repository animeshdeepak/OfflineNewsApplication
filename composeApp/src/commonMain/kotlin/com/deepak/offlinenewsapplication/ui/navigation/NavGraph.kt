package com.deepak.offlinenewsapplication.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.deepak.offlinenewsapplication.ui.articledetail.ArticleDetailScreen
import com.deepak.offlinenewsapplication.ui.bookmarks.BookmarksScreen
import com.deepak.offlinenewsapplication.ui.feed.FeedScreen
import com.deepak.offlinenewsapplication.ui.search.SearchScreen

@Composable
fun NewsNavGraph(navController: NavHostController) {
    NavHost(navController = navController, startDestination = Destination.Feed) {
        composable<Destination.Feed> {
            FeedScreen(
                onArticleClick = { url -> navController.navigate(Destination.ArticleDetail(url)) },
                onSearchClick = { navController.navigate(Destination.Search) },
            )
        }
        composable<Destination.Search> {
            SearchScreen(
                onArticleClick = { url -> navController.navigate(Destination.ArticleDetail(url)) },
                onBack = { navController.popBackStack() },
            )
        }
        composable<Destination.Bookmarks> {
            BookmarksScreen(
                onArticleClick = { url -> navController.navigate(Destination.ArticleDetail(url)) },
            )
        }
        composable<Destination.ArticleDetail> { backStackEntry ->
            val args = backStackEntry.toRoute<Destination.ArticleDetail>()
            ArticleDetailScreen(
                url = args.url,
                onBack = { navController.popBackStack() },
            )
        }
    }
}
