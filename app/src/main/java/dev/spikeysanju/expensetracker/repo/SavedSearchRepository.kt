package dev.spikeysanju.expensetracker.repo

import dev.spikeysanju.expensetracker.data.local.SavedSearchDao
import dev.spikeysanju.expensetracker.model.SavedSearch
import javax.inject.Inject

class SavedSearchRepository @Inject constructor(private val savedSearchDao: SavedSearchDao) {
    suspend fun insert(search: SavedSearch) = savedSearchDao.insertSearch(search)
    suspend fun insertAll(searches: List<SavedSearch>) = savedSearchDao.insertSearches(searches)
    suspend fun deleteAll() = savedSearchDao.deleteAllSearches()

    suspend fun update(search: SavedSearch) = savedSearchDao.updateSearch(search)
    suspend fun delete(search: SavedSearch) = savedSearchDao.deleteSearch(search)
    fun getAllSearches() = savedSearchDao.getAllSearches()
    suspend fun getAllOnce() = savedSearchDao.getAllSearchesOnce()
}
