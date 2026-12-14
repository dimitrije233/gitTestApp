package com.example.githubusertestapp.ui.frags

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.example.githubusertestapp.ui.components.TopBar
import com.example.githubusertestapp.viewModel.WatchlistViewModel
import kotlinx.coroutines.launch

@Composable
fun WatchlistScreen(
    navController: NavController,
    viewModel: WatchlistViewModel = hiltViewModel()
) {
    val colors = MaterialTheme.colorScheme
    val items = viewModel.items
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopBar(title = "Watchlist (Followed)", onBack = { navController.popBackStack() })
        },
        containerColor = colors.background
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (items.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "No repositories in your watchlist yet.\nFollow repositories from their details screen.",
                        color = colors.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(items, key = { it.fullName }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    navController.navigate("details/${item.owner}/${item.repoName}")
                                }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    item.fullName,
                                    color = colors.onSurface,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    "Added locally",
                                    color = colors.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            TextButton(onClick = {
                                scope.launch {
                                    viewModel.toggle(item.fullName)
                                }
                            }) {
                                Text("Unfollow", color = colors.error)
                            }
                        }
                        HorizontalDivider(
                            color = colors.surfaceVariant,
                            modifier = Modifier.height(1.dp).fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
