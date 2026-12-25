package com.waveskein.presentation

import com.waveskein.domain.model.CatalogSettings
import com.waveskein.domain.model.Favorite
import com.waveskein.domain.model.HiddenStations
import com.waveskein.domain.model.PlaybackState
import com.waveskein.domain.model.Station
import com.waveskein.domain.model.StationFailure
import com.waveskein.domain.model.StationPage
import com.waveskein.domain.model.StationQuery
import com.waveskein.domain.player.RadioPlayer
import com.waveskein.domain.repository.CatalogSettingsRepository
import com.waveskein.domain.repository.FavoriteRepository
import com.waveskein.domain.repository.HiddenStationRepository
import com.waveskein.domain.repository.SearchHistoryRepository
import com.waveskein.domain.repository.StationFailureRepository
import com.waveskein.domain.repository.StationRepository
import java.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeStations(private val stations: List<Station>) : StationRepository {
    override suspend fun search(query: StationQuery, page: Int) =
        Result.success(StationPage(query.applyTo(stations), hasMore = false))

    override suspend fun searchSaved(query: StationQuery) = query.applyTo(stations)

    override suspend fun reportClick(stationId: String) = Unit
}

class FakeCatalogSettings : CatalogSettingsRepository {
    private var settings = CatalogSettings()

    override suspend fun load() = settings

    override suspend fun save(settings: CatalogSettings) {
        this.settings = settings
    }
}

class FakeFavorites : FavoriteRepository {
    private val saved = MutableStateFlow(emptyList<Station>())
    override val favorites = saved.map { it }

    override suspend fun toggle(station: Station) {
        saved.value = if (station in saved.value) saved.value - station else saved.value + station
    }

    override suspend fun getAll() = saved.value.map { Favorite(it, Instant.EPOCH) }

    override suspend fun remove(stationId: String) = null

    override suspend fun add(favorites: List<Favorite>) = 0
}

class FakeHiddenStations : HiddenStationRepository {
    override val hidden = MutableStateFlow(HiddenStations())

    override suspend fun refreshIfOld() = Unit
}

class FakeFailures : StationFailureRepository {
    override val failures = MutableStateFlow(emptyMap<String, StationFailure>())

    override suspend fun recordFailure(stationId: String) = Unit

    override suspend fun recordSuccess(stationId: String) = Unit

    override suspend fun clear() = Unit
}

class FakeHistory(vararg queries: String) : SearchHistoryRepository {
    override val queries = MutableStateFlow(queries.toList())

    override suspend fun add(query: String) {
        queries.value += query
    }

    override suspend fun remove(query: String) {
        queries.value -= query
    }

    override suspend fun clear() {
        queries.value = emptyList()
    }
}

class FakePlayer : RadioPlayer {
    override val state = MutableStateFlow(PlaybackState())

    override fun play(station: Station) {
        state.value = PlaybackState(station, status = PlaybackState.Status.PLAYING)
    }

    override fun togglePlayback() = Unit

    override fun stop() = Unit
}
