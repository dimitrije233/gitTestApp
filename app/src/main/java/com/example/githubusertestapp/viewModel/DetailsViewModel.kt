package com.example.githubusertestapp.viewModel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.githubusertestapp.model.Repo
import com.example.githubusertestapp.model.Tag
import com.example.githubusertestapp.model.User
import com.example.githubusertestapp.repos.GitHubRepository
import com.example.githubusertestapp.utils.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val KEY_USER = "user"
private const val KEY_REPO = "repo"

@HiltViewModel
class DetailsViewModel @Inject constructor(
    private val repository: GitHubRepository,
    private val savedStateHandle: SavedStateHandle
): ViewModel() {
    var headerState by mutableStateOf<Resource<Pair<User, Repo>>>(Resource.Loading)
        private set
    var tagsState by mutableStateOf<Resource<List<Tag>>>(Resource.Loading)
        private set
    var readmeState by mutableStateOf<Resource<String>>(Resource.Loading)
        private set

    init {
        val user = savedStateHandle.get<String>(KEY_USER) ?: ""
        val repo = savedStateHandle.get<String>(KEY_REPO) ?: ""
        if (user.isNotBlank() && repo.isNotBlank()) {
            loadDetails(user, repo)
        }
    }

    fun loadDetails(user: String, repo: String) {
        savedStateHandle[KEY_USER] = user
        savedStateHandle[KEY_REPO] = repo

        viewModelScope.launch {
            headerState = Resource.Loading
            tagsState = Resource.Loading
            readmeState = Resource.Loading

            // Run requests in parallel
            val deferredUser = async { repository.getUser(user) }
            val deferredRepo = async { repository.getRepoDetails(user, repo) }
            val deferredTags = async { repository.getRepoTags(user, repo) }
            val deferredReadme = async { repository.getRepoReadme(user, repo) }

            val userResult = deferredUser.await()
            val repoResult = deferredRepo.await()
            val tagsResult = deferredTags.await()
            val readmeResult = deferredReadme.await()

            if (userResult.isSuccess && repoResult.isSuccess) {
                headerState = Resource.Success(userResult.getOrThrow() to repoResult.getOrThrow())
            } else {
                headerState = Resource.Error("Failed loading repo or user")
            }

            tagsState = tagsResult.fold(
                onSuccess = { Resource.Success(it) },
                onFailure = { Resource.Error(it.message ?: "Failed loading tags") }
            )

            readmeState = readmeResult.fold(
                onSuccess = { Resource.Success(it) },
                onFailure = { Resource.Error(it.message ?: "README not available") }
            )
        }
    }
}
