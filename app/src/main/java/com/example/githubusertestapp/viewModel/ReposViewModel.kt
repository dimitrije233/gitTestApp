package com.example.githubusertestapp.viewModel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.githubusertestapp.model.Repo
import com.example.githubusertestapp.model.User
import com.example.githubusertestapp.repos.GitHubRepository
import com.example.githubusertestapp.utils.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val KEY_USERNAME = "username"

@HiltViewModel
class ReposViewModel @Inject constructor(
    private val repository: GitHubRepository,
    private val savedStateHandle: SavedStateHandle
): ViewModel() {
    var state by mutableStateOf<Resource<List<Repo>>>(Resource.Loading)
        private set

    var userState by mutableStateOf<Resource<User>>(Resource.Loading)
        private set

    var searchQuery by mutableStateOf("")
        private set

    init {
        val username = savedStateHandle.get<String>(KEY_USERNAME) ?: ""
        if (username.isNotBlank()) {
            loadRepos(username)
        }
    }

    fun onSearchQueryChange(query: String) {
        searchQuery = query
    }

    fun loadRepos(username: String) {
        savedStateHandle[KEY_USERNAME] = username
        viewModelScope.launch {
            state = Resource.Loading
            userState = Resource.Loading

            val userDeferred = async { repository.getUser(username) }
            val reposDeferred = async { repository.getUserRepos(username) }

            val userResult = userDeferred.await()
            val reposResult = reposDeferred.await()

            userResult
                .onSuccess { userState = Resource.Success(it) }
                .onFailure { userState = Resource.Error(it.message ?: "Failed to find user") }

            reposResult
                .onSuccess { state = Resource.Success(it) }
                .onFailure {
                    // If user was found but repos failed (e.g. 0 repos or forbidden), don't fail completely
                    state = if (userResult.isSuccess) {
                        Resource.Success(emptyList())
                    } else {
                        Resource.Error(it.message ?: "Unknown error")
                    }
                }
        }
    }
}
