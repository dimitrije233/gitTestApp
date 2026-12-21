package com.example.githubusertestapp.ui.frags

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.githubusertestapp.utils.Resource
import com.example.githubusertestapp.viewModel.HotRepositoriesViewModel
import com.example.githubusertestapp.viewModel.SearchUsersViewModel
import com.example.githubusertestapp.viewModel.WatchlistViewModel
import kotlinx.coroutines.launch

@Composable
fun MainHubScreen(
    navController: NavController,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    searchUsersViewModel: SearchUsersViewModel = hiltViewModel(),
    watchlistViewModel: WatchlistViewModel = hiltViewModel(),
    hotRepositoriesViewModel: HotRepositoriesViewModel = hiltViewModel()
) {
    var selectedTab by remember { mutableStateOf(0) }
    val colors = MaterialTheme.colorScheme
    val searchState = searchUsersViewModel.state
    val searchQuery = searchUsersViewModel.query
    val watchlistItems = watchlistViewModel.items
    val hotState = hotRepositoriesViewModel.state
    val scope = rememberCoroutineScope()

    ScaffoldWithTabs(
        selectedTab = selectedTab,
        onTabSelected = { selectedTab = it },
        colors = colors,
        isDarkTheme = isDarkTheme,
        onToggleTheme = onToggleTheme
    ) {
        when (selectedTab) {
            0 -> {
                // User & Profile Discovery Tab
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Search GitHub Users", color = colors.onSurface, fontFamily = FontFamily.Monospace)
                    Spacer(Modifier.height(8.dp))
                    TextField(
                        value = searchQuery,
                        onValueChange = searchUsersViewModel::onQueryChange,
                        placeholder = { Text("e.g. jack", color = colors.onSurfaceVariant) },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedTextColor = colors.onSurface,
                            unfocusedTextColor = colors.onSurface,
                            focusedContainerColor = colors.surface,
                            unfocusedContainerColor = colors.surface,
                            cursorColor = colors.primary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(16.dp))

                    when (searchState) {
                        is Resource.Loading -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = colors.primary)
                            }
                        }
                        is Resource.Error -> {
                            Text("Error: ${searchState.message}", color = colors.error)
                        }
                        is Resource.Success -> {
                            val users = searchState.data
                            if (users.isEmpty()) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(if (searchQuery.isBlank()) "Type to search GitHub users..." else "No users found matching '$searchQuery'", color = colors.onSurfaceVariant)
                                }
                            } else {
                                LazyColumn(modifier = Modifier.fillMaxSize()) {
                                    items(users, key = { it.login }) { user ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    navController.navigate("repos/${user.login}")
                                                }
                                                .padding(vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            AsyncImage(
                                                model = user.avatar_url,
                                                contentDescription = "Avatar of ${user.login}",
                                                modifier = Modifier.size(50.dp).clip(CircleShape)
                                            )
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(user.login, color = colors.onSurface, style = MaterialTheme.typography.titleMedium)
                                                Text(user.bio ?: "View profile & repositories", color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                                            }
                                            Button(
                                                onClick = { navController.navigate("profile/${user.login}") },
                                                colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceVariant)
                                            ) {
                                                Text("Profile", color = colors.onSurface)
                                            }
                                        }
                                        HorizontalDivider(color = colors.surfaceVariant, modifier = Modifier.height(1.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                // Watchlist Tab
                Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    Text("Watchlist (${watchlistItems.size})", color = colors.onSurface, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(16.dp))
                    if (watchlistItems.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No repositories in watchlist.\nFollow repos from their details screen.", color = colors.onSurfaceVariant)
                        }
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            items(watchlistItems, key = { it.fullName }) { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            navController.navigate("details/${item.owner}/${item.repoName}")
                                        }
                                        .padding(vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.fullName, color = colors.onSurface, style = MaterialTheme.typography.titleMedium)
                                        Text("Added locally", color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                                    }
                                    Button(
                                        onClick = { navController.navigate("details/${item.owner}/${item.repoName}") },
                                        colors = ButtonDefaults.buttonColors(containerColor = colors.primary)
                                    ) {
                                        Text("View", color = colors.onPrimary)
                                    }
                                }
                                HorizontalDivider(color = colors.surfaceVariant, modifier = Modifier.height(1.dp))
                            }
                        }
                    }
                }
            }
            2 -> {
                // Hot Repositories Tab
                val hotMode = hotRepositoriesViewModel.currentMode
                Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    Text("Hot Repositories", color = colors.onSurface, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.titleLarge)
                    Text("Repositories gaining stars fastest, computed from the bundled daily snapshot history (no live search)", color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(12.dp))

                    // Time window filter buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Day", "Week", "Month").forEach { mode ->
                            val isSelected = hotMode == mode
                            Button(
                                onClick = { hotRepositoriesViewModel.loadHotRepos(mode) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSelected) colors.primary else colors.surfaceVariant
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = mode,
                                    color = if (isSelected) colors.onPrimary else colors.onSurface
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    when (hotState) {
                        is Resource.Loading -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = colors.primary)
                            }
                        }
                        is Resource.Error -> {
                            Text("Error: ${hotState.message}", color = colors.error)
                        }
                        is Resource.Success -> {
                            val hotRepos = hotState.data
                            val windowLabel = when (hotMode) {
                                "Day" -> "1 day"
                                "Week" -> "7 days"
                                "Month" -> "30 days"
                                else -> "window"
                            }
                            if (hotRepos.isEmpty()) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(
                                        "No repositories show star growth in this window yet. Snapshots are collected daily.",
                                        color = colors.onSurfaceVariant,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            } else {
                                LazyColumn(modifier = Modifier.fillMaxSize()) {
                                    items(hotRepos, key = { it.fullName }) { repo ->
                                        val parts = repo.fullName.split("/")
                                        val isWatched = parts.size == 2 && watchlistItems.any { it.fullName == repo.fullName }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    if (parts.size == 2) {
                                                        navController.navigate("details/${parts[0]}/${parts[1]}")
                                                    }
                                                }
                                                .padding(vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (!repo.ownerAvatarUrl.isNullOrBlank()) {
                                                AsyncImage(
                                                    model = repo.ownerAvatarUrl,
                                                    contentDescription = "Avatar of owner",
                                                    modifier = Modifier.size(50.dp).clip(CircleShape)
                                                )
                                            } else {
                                                Box(
                                                    modifier = Modifier.size(50.dp).clip(CircleShape)
                                                        .background(if (isDarkTheme) colors.primaryContainer else colors.secondaryContainer),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = parts.getOrElse(0) { repo.fullName }.firstOrNull()?.uppercase() ?: "?",
                                                        color = if (isDarkTheme) colors.onPrimaryContainer else colors.onSecondaryContainer,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(repo.fullName, color = colors.onSurface, style = MaterialTheme.typography.titleMedium)
                                                Text(
                                                    "Stars: ${repo.currentStars} • Forks: ${repo.forks}",
                                                    color = colors.primary,
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                                Text(
                                                    "Last push: ${repo.pushedAt?.substringBefore("T") ?: "unknown"} • Gained ${repo.velocity} stars in the last $windowLabel",
                                                    color = colors.onSurfaceVariant,
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                            Button(
                                                onClick = {
                                                    if (parts.size == 2) {
                                                        scope.launch { watchlistViewModel.toggle(repo.fullName) }
                                                    }
                                                },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (isWatched) colors.errorContainer else colors.primary
                                                )
                                            ) {
                                                Text(if (isWatched) "Unfollow" else "Follow", color = if (isWatched) colors.error else colors.onPrimary)
                                            }
                                        }
                                        HorizontalDivider(color = colors.surfaceVariant, modifier = Modifier.height(1.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScaffoldWithTabs(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    colors: androidx.compose.material3.ColorScheme,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    content: @Composable () -> Unit
) {
    androidx.compose.material3.Scaffold(
        topBar = {
            Column(modifier = Modifier.background(colors.background)) {
                androidx.compose.material3.CenterAlignedTopAppBar(
                    title = { Text("GitHub Companion", color = colors.onSurface, fontFamily = FontFamily.Monospace) },
                    actions = {
                        Button(
                            onClick = onToggleTheme,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceVariant),
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Text(if (isDarkTheme) "Switch to Light" else "Switch to Dark", color = colors.onSurface)
                        }
                    },
                    colors = androidx.compose.material3.TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = colors.background)
                )
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = colors.background,
                    contentColor = colors.primary
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { onTabSelected(0) },
                        modifier = Modifier.weight(1f),
                        text = { Text("User Search", color = if (selectedTab == 0) colors.primary else colors.onSurfaceVariant) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { onTabSelected(1) },
                        modifier = Modifier.weight(1f),
                        text = { Text("Watchlist", color = if (selectedTab == 1) colors.primary else colors.onSurfaceVariant) }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { onTabSelected(2) },
                        modifier = Modifier.weight(1f),
                        text = { Text("Hot Repos", color = if (selectedTab == 2) colors.primary else colors.onSurfaceVariant) }
                    )
                }
                HorizontalDivider(color = colors.surfaceVariant, modifier = Modifier.height(1.dp))
            }
        },
        containerColor = colors.background
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            content()
        }
    }
}
