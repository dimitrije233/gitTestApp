package com.example.githubusertestapp.repos

import android.content.Context
import com.example.githubusertestapp.model.HotRepo
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Data source for the Hot tab: reads the bundled snapshot asset and computes
 * local star growth without hitting the live GitHub Search API.
 */
class HotSnapshotsRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    suspend fun loadHot(daysBack: Int): Result<List<HotRepo>> = withContext(Dispatchers.IO) {
        try {
            val json = context.assets.open(ASSET_PATH).bufferedReader().use { it.readText() }
            Result.success(computeHot(daysBack, parseSnapshots(json)))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        private const val ASSET_PATH = "snapshots.json"
    }
}