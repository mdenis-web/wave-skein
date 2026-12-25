package com.waveskein.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.TypeConverters
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** Data that stays on this device and is not backed up. */
@Database(entities = [CachedStationEntity::class, SearchHistoryEntity::class], version = 1)
@TypeConverters(ListConverter::class)
abstract class CacheDatabase : RoomDatabase() {
    abstract fun stations(): CachedStationDao

    abstract fun searchHistory(): SearchHistoryDao
}

@Entity(tableName = "stations", primaryKeys = ["id"])
data class CachedStationEntity(@Embedded val station: StationFields, val savedAtMs: Long)

@Dao
interface CachedStationDao {
    @Query("SELECT * FROM stations ORDER BY clickCount DESC")
    suspend fun getAll(): List<CachedStationEntity>

    @Upsert
    suspend fun upsert(stations: List<CachedStationEntity>)

    @Query("DELETE FROM stations WHERE savedAtMs < :timeMs")
    suspend fun deleteSavedBefore(timeMs: Long)

    @Query("DELETE FROM stations")
    suspend fun clear()

    @Query("SELECT COALESCE(SUM(LENGTH(CAST(id || name || streamUrl || faviconUrl || tags AS BLOB))), 0) FROM stations")
    suspend fun sizeBytes(): Long
}

@Entity(tableName = "search_history")
data class SearchHistoryEntity(@PrimaryKey val text: String, val usedAtMs: Long)

@Dao
interface SearchHistoryDao {
    @Query("SELECT text FROM search_history ORDER BY usedAtMs DESC")
    fun observe(): Flow<List<String>>

    @Transaction
    suspend fun add(entry: SearchHistoryEntity, limit: Int) {
        upsert(entry)
        keepLatest(limit)
    }

    @Upsert
    suspend fun upsert(entry: SearchHistoryEntity)

    @Query(
        "DELETE FROM search_history WHERE text NOT IN " +
            "(SELECT text FROM search_history ORDER BY usedAtMs DESC LIMIT :limit)",
    )
    suspend fun keepLatest(limit: Int)

    @Query("DELETE FROM search_history WHERE text = :text")
    suspend fun delete(text: String)

    @Query("DELETE FROM search_history")
    suspend fun clear()
}
