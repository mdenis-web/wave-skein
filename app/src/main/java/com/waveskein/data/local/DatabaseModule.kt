package com.waveskein.data.local

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun cacheDatabase(@ApplicationContext context: Context): CacheDatabase =
        Room.databaseBuilder(context, CacheDatabase::class.java, "cache.db").build()

    /** The backup rules refer to the file by its name. */
    @Provides
    @Singleton
    fun favoritesDatabase(@ApplicationContext context: Context): FavoritesDatabase =
        Room.databaseBuilder(context, FavoritesDatabase::class.java, "favorites.db").build()

    @Provides
    fun cachedStationDao(database: CacheDatabase): CachedStationDao = database.stations()

    @Provides
    fun catalogCopyDao(database: CacheDatabase): CatalogCopyDao = database.catalogCopy()

    @Provides
    fun searchHistoryDao(database: CacheDatabase): SearchHistoryDao = database.searchHistory()

    @Provides
    fun favoriteDao(database: FavoritesDatabase): FavoriteDao = database.favorites()
}
