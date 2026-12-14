package com.example.githubusertestapp.viewModel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.githubusertestapp.local.WatchlistItem
import com.example.githubusertestapp.repos.WatchlistRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Exposes the local watchlist (persisted in Room) and toggle actions. Keeps the
 * list refreshed whenever it changes, and answers "is this repo watched?" for
 * any full name without blocking the UI thread when possible.
 */
@HiltViewModel
class WatchlistViewModel @Inject constructor(
    private val repository: WatchlistRepository
) : ViewModel() {

    var items by mutableStateOf<List<WatchlistItem>>(emptyList())
        private set

    init {
        viewModelScope.launch {
            repository.observeAll().collect { items = it }
        }
    }

    /** True if the exact owner/repo is in the local watchlist. */
    suspend fun isWatched(fullName: String): Boolean =
        repository.isWatched(fullName)

    suspend fun toggle(fullName: String) {
        repository.toggle(fullName)
    }
}