package com.deepak.offlinenewsapplication

import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.deepak.offlinenewsapplication.ui.navigation.Destination
import com.deepak.offlinenewsapplication.ui.navigation.NewsBottomBar
import com.deepak.offlinenewsapplication.ui.navigation.NewsNavGraph
import com.deepak.offlinenewsapplication.ui.theme.OfflineNewsApplicationTheme

@Composable
fun App() {
    OfflineNewsApplicationTheme {
        val navController = rememberNavController()
        val currentDestination = navController.currentBackStackEntryAsState().value?.destination
        val showBottomBar = currentDestination?.hasRoute<Destination.Feed>() == true ||
            currentDestination?.hasRoute<Destination.Bookmarks>() == true

        Scaffold(
            bottomBar = {
                if (showBottomBar) {
                    NewsBottomBar(
                        currentDestination = currentDestination,
                        onNavigate = { destination ->
                            navController.navigate(destination) {
                                popUpTo(Destination.Feed) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                    )
                }
            },
        ) {
            // Each screen owns its own Scaffold/TopAppBar and applies its own content padding.
            NewsNavGraph(navController = navController)
        }
    }
}
