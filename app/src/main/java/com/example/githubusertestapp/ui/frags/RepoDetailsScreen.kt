package com.example.githubusertestapp.ui.frags

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.githubusertestapp.ui.components.TopBar
import com.example.githubusertestapp.utils.Resource
import com.example.githubusertestapp.viewModel.DetailsViewModel
import com.example.githubusertestapp.viewModel.WatchlistViewModel
import kotlinx.coroutines.launch

@Composable
fun RepoDetailsScreen(user: String, repo: String, navController: NavController,
                      viewModel: DetailsViewModel = hiltViewModel(),
                      watchlistViewModel: WatchlistViewModel = hiltViewModel()) {
    LaunchedEffect(user, repo) { viewModel.loadDetails(user, repo) }
    val headerState = viewModel.headerState
    val tagsState = viewModel.tagsState
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val fullName = "$user/$repo"
    val isWatched = watchlistViewModel.items.any { it.fullName == fullName }
    Scaffold(
        topBar = {
            TopBar(title = "Repo Details", onBack = { navController.popBackStack() })
        },
        containerColor = colors.background
    ) { padding ->
        LazyColumn(modifier = Modifier.padding(padding)) {
            item {
                when (headerState) {
                    is Resource.Loading -> CircularProgressIndicator(color = colors.primary)
                    is Resource.Error -> Text(
                        "Error: ${headerState.message}",
                        color = colors.error
                    )

                    is Resource.Success -> {
                        val (userInfo, repoInfo) = headerState.data
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AsyncImage(
                                model = userInfo.avatar_url,
                                contentDescription = "Avatar of ${userInfo.login}",
                                modifier = Modifier
                                    .size(80.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        navController.navigate("profile/${userInfo.login}")
                                    }
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    userInfo.login,
                                    color = colors.onSurface
                                )
                                Text(
                                    repoInfo.name,
                                    color = colors.onSurface
                                )
                                Text(
                                    "Forks: ${repoInfo.forks_count} Stars: ${repoInfo.stargazers_count}",
                                    color = colors.onSurfaceVariant
                                )
                                Spacer(Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        scope.launch { watchlistViewModel.toggle(fullName) }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isWatched) colors.errorContainer else colors.primary
                                    )
                                ) {
                                    Text(if (isWatched) "Unfollow Repo" else "Follow Repo")
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }

            when (tagsState) {
                is Resource.Loading -> item { CircularProgressIndicator(color = colors.primary) }
                is Resource.Error -> item { Text("${tagsState.message}", color = colors.error) }
                is Resource.Success -> {
                    items(tagsState.data) { tag ->
                        Column(modifier = Modifier.padding(vertical = 8.dp)) {
                            Text(
                                tag.name,
                                color = colors.onSurface,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                tag.commit.sha,
                                color = colors.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall
                            )
                            HorizontalDivider(
                                color = colors.onSurface,
                                modifier = Modifier
                                    .height(1.dp)
                                    .fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}
