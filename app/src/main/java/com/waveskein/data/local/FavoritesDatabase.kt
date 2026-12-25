package com.waveskein.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.TypeConverters
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** Kept apart from the cache, because only this file is backed up. */
@Database(entities = [FavoriteEntity::class], version = 1)
@TypeConverters(ListConverter::class)
abstract class FavoritesDatabase : RoomDatabase() {
    abstract fun favorites(): FavoriteDao
}

@Entity(tableName = "favorites", primaryKeys = ["id"])
data class FavoriteEntity(@Embedded val station: StationFields, val addedAtMs: Long)

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites ORDER BY addedAtMs DESC")
    fun observe(): Flow<List<FavoriteEntity>>

    @Query("SELECT * FROM favorites ORDER BY addedAtMs DESC")
    suspend fun getAll(): List<FavoriteEntity>

    @Query("SELECT * FROM favorites WHERE id = :id")
    suspend fun find(id: String): FavoriteEntity?

    @Transaction
    suspend fun remove(id: String): FavoriteEntity? = find(id)?.also { delete(id) }

    @Transaction
    suspend fun toggle(favorite: FavoriteEntity) {
        if (delete(favorite.station.id) == 0) insert(favorite)
    }

    @Insert
    suspend fun insert(favorite: FavoriteEntity)

    /** Returns -1 in place of every station that is a favorite already. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNew(favorites: List<FavoriteEntity>): List<Long>

    @Query("DELETE FROM favorites WHERE id = :id")
    suspend fun delete(id: String): Int

    /** Refreshes the copies of stations that are favorites and ignores the others. */
    @Update(entity = FavoriteEntity::class)
    suspend fun update(stations: List<StationFields>)
}
