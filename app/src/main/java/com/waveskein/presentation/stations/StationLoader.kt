package com.waveskein.presentation.stations

import com.waveskein.core.error.AppError
import com.waveskein.core.error.ErrorReporter
import com.waveskein.domain.model.Station
import com.waveskein.domain.model.StationPage
import com.waveskein.domain.model.StationQuery
import com.waveskein.domain.model.unavailableIds
import com.waveskein.domain.network.NetworkMonitor
import com.waveskein.domain.repository.HiddenStationRepository
import com.waveskein.domain.repository.StationFailureRepository
import com.waveskein.domain.repository.StationRepository
import java.time.Clock
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeoutOrNull

/** Loads the station list page by page, and takes the stations from the device when the directory does not answer. */
class StationLoader @Inject constructor(
    private val repository: StationRepository,
    private val stationFailures: StationFailureRepository,
    private val hiddenStations: HiddenStationRepository,
    private val network: NetworkMonitor,
    private val errors: ErrorReporter,
    private val clock: Clock,
) {
    private val nextPageRequests = Channel<Unit>(Channel.CONFLATED)

    /** On a refresh nothing is emitted before the answer, so the old list stays on the screen. */
    fun load(query: StationQuery, isRefresh: Boolean): Flow<StationsUiState> =
        // The list of hidden stations may come later than the catalog.
        combine(loadAll(query, isRefresh), hiddenStations.hidden) { state, hidden ->
            if (state is StationsUiState.Loaded) state.copy(stations = hidden.applyTo(state.stations)) else state
        }

    private fun loadAll(query: StationQuery, isRefresh: Boolean): Flow<StationsUiState> = flow {
        val start = if (isRefresh) null else whileLoading(query).also { emit(it) }
        var isShown = false
        val answer = coroutineScope {
            val request = async { repository.search(query, page = 0) }
            if (start == StationsUiState.Loading && withTimeoutOrNull(PATIENCE) { request.join() } == null) {
                isShown = emitFound(query)
            }
            request.await()
        }
        answer.fold(onSuccess = { emitPages(query, it) }, onFailure = { emitOffline(query, isShown) })
    }

    fun requestNextPage() {
        nextPageRequests.trySend(Unit)
    }

    /** The start list opens at once from the saved stations. Other saved lists are incomplete, so they wait. */
    private suspend fun whileLoading(query: StationQuery): StationsUiState {
        val saved = if (query == StationQuery()) repository.searchSaved(query) else emptyList()
        return if (saved.isEmpty()) StationsUiState.Loading else StationsUiState.Loaded(saved.unavailableLast())
    }

    private suspend fun FlowCollector<StationsUiState>.emitPages(query: StationQuery, firstPage: StationPage) {
        // A request made for the previous list does not count.
        nextPageRequests.tryReceive()
        var state = StationsUiState.Loaded(
            stations = firstPage.stations.unavailableLast(),
            nextPage = if (firstPage.hasMore) NextPage.LOADING else NextPage.NONE,
        )
        emit(state)
        while (state.nextPage != NextPage.NONE) {
            nextPageRequests.receive()
            emit(state.copy(nextPage = NextPage.LOADING))
            state = repository.search(query, state.pageCount).fold(
                onSuccess = { state + it },
                onFailure = {
                    // An empty list has no row that could show the failure.
                    if (state.stations.isEmpty()) return emitOffline(query)
                    state.copy(nextPage = NextPage.FAILED)
                },
            )
            emit(state)
        }
    }

    private suspend operator fun StationsUiState.Loaded.plus(page: StationPage): StationsUiState.Loaded {
        val knownIds = stations.map { it.id }.toSet()
        return StationsUiState.Loaded(
            stations = stations + page.stations.filter { it.id !in knownIds }.unavailableLast(),
            pageCount = pageCount + 1,
            nextPage = if (page.hasMore) NextPage.LOADING else NextPage.NONE,
        )
    }

    /** When the stations are on the screen already, they stay: a random list would be shuffled again. */
    private suspend fun FlowCollector<StationsUiState>.emitOffline(query: StationQuery, isShown: Boolean = false) {
        val error = if (network.isOnline()) AppError.DIRECTORY_UNAVAILABLE else AppError.NO_CONNECTION
        val isShownAtOnce = isShown || emitFound(query)
        if (isShownAtOnce) errors.report(error)
        val isShownLater = repository.updateOfflineCopy() && emitFound(query)
        if (isShownAtOnce) return
        if (isShownLater) errors.report(error) else emit(StationsUiState.Failed(error))
    }

    /** Returns false when the device has no such stations. */
    private suspend fun FlowCollector<StationsUiState>.emitFound(query: StationQuery): Boolean {
        val stations = repository.searchOffline(query)
        if (stations.isNotEmpty()) emit(StationsUiState.Loaded(stations.unavailableLast()))
        return stations.isNotEmpty()
    }

    /** The order is set once per page, so that a row does not jump away right after a tap. */
    private suspend fun List<Station>.unavailableLast(): List<Station> {
        val unavailable = stationFailures.failures.first().unavailableIds(clock.instant())
        return sortedBy { it.id in unavailable }
    }

    private companion object {
        /** By this time every directory server has been asked. A blocked one may keep silent much longer. */
        val PATIENCE = 3.seconds
    }
}
