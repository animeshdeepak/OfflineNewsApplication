package com.deepak.offlinenewsapplication

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.deepak.offlinenewsapplication.ui.theme.OfflineNewsApplicationTheme

// Placeholder root composable — replaced by the full NavHost + bottom bar in Phase 4.
@Composable
fun App() {
    OfflineNewsApplicationTheme {
        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
            Text(
                text = "Offline News",
                modifier = Modifier.padding(innerPadding),
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}
