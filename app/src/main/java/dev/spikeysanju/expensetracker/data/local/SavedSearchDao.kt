package dev.spikeysanju.expensetracker.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import dev.spikeysanju.expensetracker.model.SavedSearch
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedSearchDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSearch(search: SavedSearch): Long
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSearches(searches: List<SavedSearch>): List<Long>


    @Update(onConflict = OnConflictStrategy.REPLACE)
    suspend fun updateSearch(search: SavedSearch): Int

    @Delete
    suspend fun deleteSearch(search: SavedSearch): Int
    @Query("DELETE FROM saved_searches")
    suspend fun deleteAllSearches(): Int


    @Query("SELECT * FROM saved_searches ORDER BY createdAt DESC")
    fun getAllSearches(): Flow<List<SavedSearch>>

    @Query("SELECT * FROM saved_searches ORDER BY createdAt DESC")
    suspend fun getAllSearchesOnce(): List<SavedSearch>
}
