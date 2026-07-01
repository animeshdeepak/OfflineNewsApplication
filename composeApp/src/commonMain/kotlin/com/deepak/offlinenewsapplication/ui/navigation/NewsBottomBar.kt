package com.deepak.offlinenewsapplication.ui.navigation

import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute

@Composable
fun NewsBottomBar(
    currentDestination: NavDestination?,
    onNavigate: (Destination) -> Unit,
) {
    NavigationBar {
        NavigationBarItem(
            selected = currentDestination?.hasRoute<Destination.Feed>() == true,
            onClick = { onNavigate(Destination.Feed) },
            icon = { Text("📰") },
            label = { Text("Feed") },
        )
        NavigationBarItem(
            selected = currentDestination?.hasRoute<Destination.Bookmarks>() == true,
            onClick = { onNavigate(Destination.Bookmarks) },
            icon = { Text("★") },
            label = { Text("Bookmarks") },
        )
    }
}
