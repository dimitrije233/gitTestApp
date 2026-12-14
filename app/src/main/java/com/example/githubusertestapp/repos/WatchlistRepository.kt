package com.example.githubusertestapp.repos

import com.example.githubusertestapp.local.WatchlistDao
import com.example.githubusertestapp.local.WatchlistItem
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Thin local-access layer over [WatchlistDao]. Keeps the "owner/repo" naming
 * parse separate so it can be unit-tested without coroutines or a database.
 */
class WatchlistRepository @Inject constructor(private val dao: WatchlistDao) {

    fun observeAll(): Flow<List<WatchlistItem>> = dao.observeAll()

    suspend fun isWatched(fullName: String): Boolean = dao.isWatched(fullName)

    suspend fun add(fullName: String) {
        val parsed = parseFullName(fullName) ?: throw IllegalArgumentException("Invalid full repository name: $fullName")
        dao.insert(
            WatchlistItem(
                fullName = fullName,
                owner = parsed.owner,
                repoName = parsed.name,
                addedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun remove(fullName: String) {
        dao.deleteByFullName(fullName)
    }

    suspend fun toggle(fullName: String): Boolean {
        val added = if (dao.isWatched(fullName)) {
            remove(fullName)
            false
        } else {
            add(fullName)
            true
        }
        return added
    }

    companion object {
        /**
         * Splits a `owner/repo` full name. Returns null for names that do not
         * contain exactly one `/`, so callers can reject malformed input instead
         * of fabricating data.
         */
        fun parseFullName(fullName: String): FullName? {
            val slash = fullName.indexOf('/')
            if (slash <= 0 || slash != fullName.lastIndexOf('/')) return null
            val owner = fullName.substring(0, slash)
            val name = fullName.substring(slash + 1)
            if (owner.isBlank() || name.isBlank()) return null
            return FullName(owner.trim(), name.trim())
        }
    }

    data class FullName(val owner: String, val name: String)
}