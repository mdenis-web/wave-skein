package com.waveskein.presentation.stations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.waveskein.domain.model.StationQuery
import com.waveskein.domain.repository.SearchHistoryRepository
import com.waveskein.domain.repository.StationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val stations: StationRepository,
    private val history: SearchHistoryRepository,
) : ViewModel() {
    private val text = MutableStateFlow("")

    /** Names of the stations saved on the device, so typing does not send requests. */
    val suggestions: StateFlow<List<String>> = text
        .mapLatest(::suggest)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), emptyList())

    val recent: StateFlow<List<String>> = history.queries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), emptyList())

    fun onTextChange(value: String) {
        text.value = value
    }

    fun onSearch(query: String) {
        viewModelScope.launch { history.add(query) }
    }

    fun onRemove(query: String) {
        viewModelScope.launch { history.remove(query) }
    }

    fun onClearHistory() {
        viewModelScope.launch { history.clear() }
    }

    private suspend fun suggest(value: String): List<String> {
        val name = value.trim()
        if (name.length < MIN_LENGTH) return emptyList()
        return stations.searchSaved(StationQuery(name)).map { it.name }.distinct().take(MAX_SUGGESTIONS)
    }

    companion object {
        const val MIN_LENGTH = 3
        private const val MAX_SUGGESTIONS = 8
    }
}
