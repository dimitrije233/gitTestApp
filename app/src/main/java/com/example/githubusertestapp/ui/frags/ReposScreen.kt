package com.example.githubusertestapp.ui.frags

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.example.githubusertestapp.utils.Resource
import com.example.githubusertestapp.viewModel.ReposViewModel
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.example.githubusertestapp.ui.components.TopBarWithSearch


@Composable
fun ReposScreen(
    username: String,
    navController: NavController,
    viewModel: ReposViewModel = hiltViewModel()
) {
    val state = viewModel.state
    val searchQuery = viewModel.searchQuery
    val colors = MaterialTheme.colorScheme

    LaunchedEffect(username) {
        viewModel.loadRepos(username)
    }

    Scaffold(
        topBar = {
            TopBarWithSearch(
                searchText = searchQuery,
                onSearchChange = viewModel::onSearchQueryChange,
                onBack = { navController.popBackStack() })
        },
        containerColor = colors.background
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            when (state) {
                is Resource.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = colors.primary)
                    }
                }
                is Resource.Error -> {
                    Text(
                        text = state.message,
                        color = colors.error,
                        modifier = Modifier.padding(16.dp)
                    )
                }
                is Resource.Success -> {
                    val repos = state.data.filter {
                        it.name.contains(searchQuery, ignoreCase = true)
                    }

                    if (repos.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No repositories found", color = colors.onSurfaceVariant)
                        }
                    } else {
                        LazyColumn {
                            items(repos) { repo ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            navController.navigate("details/$username/${repo.name}")
                                        }
                                        .padding(16.dp)
                                ) {
                                    Text(repo.name, color = colors.onSurface, style = MaterialTheme.typography.titleMedium)
                                    Text("${repo.open_issues_count} open issues", color = colors.onSurfaceVariant)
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
    }
}
