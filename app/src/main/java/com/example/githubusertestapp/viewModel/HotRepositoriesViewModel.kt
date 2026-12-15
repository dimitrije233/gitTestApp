package com.example.githubusertestapp.viewModel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.githubusertestapp.model.RepoSearchItem
import com.example.githubusertestapp.repos.GitHubRepository
import com.example.githubusertestapp.utils.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HotRepositoriesViewModel @Inject constructor(
    private val repository: GitHubRepository
) : ViewModel() {
    var state by mutableStateOf<Resource<List<RepoSearchItem>>>(Resource.Loading)
        private set

    var currentMode by mutableStateOf("Week")
        private set

    init {
        loadHotRepos("Week")
    }

    fun loadHotRepos(mode: String = currentMode) {
        currentMode = mode
        val calendar = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
        when (mode) {
            "Day" -> calendar.add(java.util.Calendar.DAY_OF_YEAR, -1)
            "Month" -> calendar.add(java.util.Calendar.DAY_OF_YEAR, -30)
            else -> calendar.add(java.util.Calendar.DAY_OF_YEAR, -7) // Week
        }
        val dateFormat = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }
        val dateStr = dateFormat.format(calendar.time)

        val (query, sort) = when (mode) {
            "Day" -> Pair("pushed:>$dateStr stars:>1", "updated")
            "Month" -> Pair("pushed:>$dateStr stars:>100", "stars")
            else -> Pair("pushed:>$dateStr stars:>10", "stars") // Week
        }
        viewModelScope.launch {
            state = Resource.Loading
            repository.searchHotRepositories(query, sort).fold(
                onSuccess = { state = Resource.Success(it) },
                onFailure = { state = Resource.Error(it.message ?: "Failed to load hot repos") }
            )
        }
    }
}
