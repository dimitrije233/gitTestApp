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

    fun onQueryChange(newQuery: String) {
        query = newQuery
        if (newQuery.isBlank()) {
            state = Resource.Success(emptyList())
            return
        }
        viewModelScope.launch {
            state = Resource.Loading
            repository.searchUsers(newQuery).fold(
                onSuccess = { state = Resource.Success(it) },
                onFailure = { state = Resource.Error(it.message ?: "Search failed") }
            )
        }
    }
}
