package com.example.githubusertestapp.viewModel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.githubusertestapp.model.User
import com.example.githubusertestapp.repos.GitHubRepository
import com.example.githubusertestapp.utils.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SearchUsersViewModel @Inject constructor(
    private val repository: GitHubRepository
) : ViewModel() {
    var state by mutableStateOf<Resource<List<User>>>(Resource.Success(emptyList()))
        private set

    var query by mutableStateOf("")
        private set

    private var searchJob: Job? = null

    fun onQueryChange(newQuery: String) {
        query = newQuery
        if (newQuery.isBlank()) {
            searchJob?.cancel()
            state = Resource.Success(emptyList())
            return
        }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            state = Resource.Loading
            repository.searchUsers(newQuery).fold(
                onSuccess = { users ->
                    // Filter or sort so exact/prefix matches come first, and only relevant usernames are shown
                    val filtered = users.filter {
                        it.login.contains(newQuery, ignoreCase = true)
                    }.sortedWith(compareByDescending<User> {
                        it.login.equals(newQuery, ignoreCase = true)
                    }.thenByDescending {
                        it.login.startsWith(newQuery, ignoreCase = true)
                    })
                    state = Resource.Success(filtered)
                },
                onFailure = { state = Resource.Error(it.message ?: "Search failed") }
            )
        }
    }
}
