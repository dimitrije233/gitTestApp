package com.example.githubusertestapp.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WatchlistDao {
    @Query("SELECT * FROM watchlist_items ORDER BY added_at DESC")
    fun observeAll(): Flow<List<WatchlistItem>>

    @Query("SELECT * FROM watchlist_items")
    suspend fun getAll(): List<WatchlistItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: WatchlistItem)

    @Query("DELETE FROM watchlist_items WHERE full_name = :fullName")
    suspend fun deleteByFullName(fullName: String)

    @Query("SELECT EXISTS(SELECT 1 FROM watchlist_items WHERE full_name = :fullName)")
    suspend fun isWatched(fullName: String): Boolean
}
