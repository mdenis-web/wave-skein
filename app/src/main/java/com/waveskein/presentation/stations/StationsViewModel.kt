package com.waveskein.presentation.stations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.waveskein.domain.model.CatalogSettings
import com.waveskein.domain.model.PlaybackState
import com.waveskein.domain.model.Station
import com.waveskein.domain.model.StationFilter
import com.waveskein.domain.model.StationQuery
import com.waveskein.domain.model.StationSort
import com.waveskein.domain.model.unavailableIds
import com.waveskein.domain.player.RadioPlayer
import com.waveskein.domain.player.ShownStations
import com.waveskein.domain.repository.CatalogSettingsRepository
import com.waveskein.domain.repository.FavoriteRepository
import com.waveskein.domain.repository.StationFailureRepository
import com.waveskein.domain.usecase.PlayStation
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class StationsViewModel @Inject constructor(
    private val loader: StationLoader,
    private val settings: CatalogSettingsRepository,
    private val favorites: FavoriteRepository,
    private val stationFailures: StationFailureRepository,
    private val playStation: PlayStation,
    private val clock: Clock,
    private val shownStations: ShownStations,
    player: RadioPlayer,
) : ViewModel() {
    private data class Request(val query: StationQuery, val attempt: Int = 0, val isRefresh: Boolean = false)

    /** Null until the settings are read. */
    private val request = MutableStateFlow<Request?>(null)

    val playback: StateFlow<PlaybackState> = player.state

    val query: StateFlow<StationQuery> = request
        .map { it?.query ?: StationQuery() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, StationQuery())

    private val mutableIsRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = mutableIsRefreshing.asStateFlow()

    private val catalog = request.filterNotNull().flatMapLatest { current ->
        mutableIsRefreshing.value = current.isRefresh
        loader.load(current.query, current.isRefresh).onEach { state ->
            mutableIsRefreshing.value = false
            if (state is StationsUiState.Loaded) shownStations.stations = state.stations
        }
    }

    val stations: StateFlow<StationsUiState> =
        combine(catalog, stationFailures.failures, favorites.favorites) { state, failures, saved ->
            if (state is StationsUiState.Loaded) {
                state.copy(
                    unavailableIds = failures.unavailableIds(clock.instant()),
                    favoriteIds = saved.map { it.id }.toSet(),
                )
            } else {
                state
            }
        }.stateIn(viewModelScope, SharingStarted.Lazily, StationsUiState.Loading)

    init {
        viewModelScope.launch {
            val saved = settings.load()
            request.value = Request(StationQuery(sort = saved.sort, filter = saved.filter))
        }
    }

    fun onSearch(name: String) = change { it.copy(name = name.trim()) }

    fun onSortChange(sort: StationSort) = change { it.copy(sort = sort) }

    fun onFilterChange(filter: StationFilter) = change { it.copy(filter = filter) }

    /** Shows all stations again, but keeps their order. */
    fun onReset() = change { StationQuery(sort = it.sort) }

    fun onRetry() = request.update { it?.copy(attempt = it.attempt + 1, isRefresh = false) }

    /** Unlike [onRetry], keeps the current list on the screen. */
    fun onRefresh() = request.update { it?.copy(attempt = it.attempt + 1, isRefresh = true) }

    fun onNextPage() = loader.requestNextPage()

    fun onPlay(station: Station) {
        viewModelScope.launch { playStation(station) }
    }

    fun onFavoriteClick(station: Station) {
        viewModelScope.launch { favorites.toggle(station) }
    }

    private fun change(transform: (StationQuery) -> StationQuery) {
        val old = request.value ?: return
        val query = transform(old.query)
        request.value = old.copy(query = query, isRefresh = false)
        if (query.sort != old.query.sort || query.filter != old.query.filter) {
            viewModelScope.launch { settings.save(CatalogSettings(query.sort, query.filter)) }
        }
    }
}
