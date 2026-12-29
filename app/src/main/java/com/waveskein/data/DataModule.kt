package com.waveskein.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.waveskein.BuildConfig
import com.waveskein.data.catalogcopy.CatalogCopyApi
import com.waveskein.data.favoritesfile.DocumentFavoritesTransfer
import com.waveskein.data.hiddenstations.BuiltInHiddenStations
import com.waveskein.data.hiddenstations.HiddenStationsApi
import com.waveskein.data.local.RoomFavoriteRepository
import com.waveskein.data.local.RoomSearchHistoryRepository
import com.waveskein.data.network.AndroidNetworkMonitor
import com.waveskein.data.playback.Media3RadioPlayer
import com.waveskein.data.radiobrowser.RadioBrowserApi
import com.waveskein.domain.network.NetworkMonitor
import com.waveskein.domain.player.RadioPlayer
import com.waveskein.domain.repository.CatalogSettingsRepository
import com.waveskein.domain.repository.FavoriteRepository
import com.waveskein.domain.repository.FavoritesTransfer
import com.waveskein.domain.repository.SearchHistoryRepository
import com.waveskein.domain.repository.StationRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import java.util.concurrent.TimeUnit
import javax.inject.Qualifier
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

internal const val USER_AGENT = "WaveSkein/${BuildConfig.VERSION_NAME} (Android; waveskein@gmail.com)"

private const val CALL_TIMEOUT_SECONDS = 15L
private const val DOWNLOAD_TIMEOUT_MINUTES = 3L

/** Data that makes sense only on this device and is not backed up. */
@Qualifier
annotation class DeviceOnly

/** Work that must not stop together with the screen that started it. */
@Qualifier
annotation class ApplicationScope

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {
    @Binds
    abstract fun stationRepository(implementation: CachingStationRepository): StationRepository

    @Binds
    abstract fun favoriteRepository(implementation: RoomFavoriteRepository): FavoriteRepository

    @Binds
    abstract fun favoritesTransfer(implementation: DocumentFavoritesTransfer): FavoritesTransfer

    @Binds
    abstract fun catalogSettingsRepository(
        implementation: DataStoreCatalogSettingsRepository,
    ): CatalogSettingsRepository

    @Binds
    abstract fun searchHistoryRepository(implementation: RoomSearchHistoryRepository): SearchHistoryRepository

    @Binds
    abstract fun radioPlayer(implementation: Media3RadioPlayer): RadioPlayer

    @Binds
    abstract fun networkMonitor(implementation: AndroidNetworkMonitor): NetworkMonitor

    companion object {
        @Provides
        fun clock(): Clock = Clock.systemUTC()

        @Provides
        @Singleton
        @ApplicationScope
        fun applicationScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

        /** The backup rules refer to the file by its name. */
        @Provides
        @Singleton
        fun preferences(@ApplicationContext context: Context): DataStore<Preferences> =
            createDataStore(context, "waveskein")

        @Provides
        @Singleton
        @DeviceOnly
        fun devicePreferences(@ApplicationContext context: Context): DataStore<Preferences> =
            createDataStore(context, "device")

        private fun createDataStore(context: Context, name: String) = PreferenceDataStoreFactory.create(
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        ) { context.preferencesDataStoreFile(name) }

        @Provides
        @Singleton
        fun httpClient(): OkHttpClient = OkHttpClient.Builder()
            .callTimeout(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                chain.proceed(chain.request().newBuilder().header("User-Agent", USER_AGENT).build())
            }.build()

        @Provides
        @Singleton
        fun retrofit(client: OkHttpClient): Retrofit {
            val json = Json { ignoreUnknownKeys = true }
            return Retrofit.Builder()
                .baseUrl("https://all.api.radio-browser.info/")
                .client(client)
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
        }

        @Provides
        @Singleton
        fun radioBrowserApi(retrofit: Retrofit): RadioBrowserApi = retrofit.create(RadioBrowserApi::class.java)

        @Provides
        @Singleton
        fun hiddenStationsApi(retrofit: Retrofit): HiddenStationsApi = retrofit.create(HiddenStationsApi::class.java)

        @Provides
        @Singleton
        fun builtInHiddenStations(@ApplicationContext context: Context) = BuiltInHiddenStations.from(context)

        /** The file has about 2 MB, so on a slow network it needs more time than other requests. */
        @Provides
        @Singleton
        fun catalogCopyApi(retrofit: Retrofit, client: OkHttpClient): CatalogCopyApi = retrofit.newBuilder()
            .client(client.newBuilder().callTimeout(DOWNLOAD_TIMEOUT_MINUTES, TimeUnit.MINUTES).build())
            .build()
            .create(CatalogCopyApi::class.java)
    }
}
