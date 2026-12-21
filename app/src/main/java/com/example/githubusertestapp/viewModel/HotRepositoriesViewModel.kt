package com.example.githubusertestapp.viewModel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.githubusertestapp.model.HotRepo
import com.example.githubusertestapp.repos.HotSnapshotsRepository
import com.example.githubusertestapp.utils.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HotRepositoriesViewModel @Inject constructor(
    private val snapshotSource: HotSnapshotsRepository
) : ViewModel() {
    var state by mutableStateOf<Resource<List<HotRepo>>>(Resource.Loading)
        private set

    var currentMode by mutableStateOf("Week")
        private set

    private var loadJob: Job? = null

    private val windowDays = mapOf("Day" to 1, "Week" to 7, "Month" to 30)

    init {
        loadHotRepos("Week")
    }

    fun loadHotRepos(mode: String) {
        if (!windowDays.containsKey(mode)) return
        currentMode = mode
        // Cancel any pending load so a slower previous mode calculation
        // can never overwrite the state of a newer mode selection.
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            state = Resource.Loading
            val daysBack = windowDays[mode]!!
            snapshotSource.loadHot(daysBack).fold(
                onSuccess = { state = Resource.Success(it) },
                onFailure = { state = Resource.Error(it.message ?: "Failed to load hot repositories") }
            )
        }
    }
}