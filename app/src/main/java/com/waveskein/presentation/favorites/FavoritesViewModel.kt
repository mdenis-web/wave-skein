package com.waveskein.presentation.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.waveskein.core.error.AppError
import com.waveskein.core.error.ErrorReporter
import com.waveskein.domain.model.Favorite
import com.waveskein.domain.model.PlaybackState
import com.waveskein.domain.model.Station
import com.waveskein.domain.model.unavailableIds
import com.waveskein.domain.player.RadioPlayer
import com.waveskein.domain.repository.FavoriteRepository
import com.waveskein.domain.repository.FavoritesTransfer
import com.waveskein.domain.repository.ImportResult
import com.waveskein.domain.repository.StationFailureRepository
import com.waveskein.domain.repository.WrongFileException
import com.waveskein.domain.usecase.PlayStation
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface FavoritesUiState {
    data object Loading : FavoritesUiState

    data class Loaded(val stations: List<Station>, val unavailableIds: Set<String> = emptySet()) : FavoritesUiState
}

sealed interface FavoritesNotice {
    /** Holds every station removed while the notice is on the screen, so one tap brings them all back. */
    data class Removed(val favorites: List<Favorite>) : FavoritesNotice

    data class Exported(val count: Int) : FavoritesNotice

    data class Imported(val result: ImportResult) : FavoritesNotice
}

@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val favorites: FavoriteRepository,
    private val transfer: FavoritesTransfer,
    private val playStation: PlayStation,
    private val errors: ErrorReporter,
    player: RadioPlayer,
    stationFailures: StationFailureRepository,
    clock: Clock,
) : ViewModel() {
    val playback: StateFlow<PlaybackState> = player.state

    val state: StateFlow<FavoritesUiState> = combine(favorites.favorites, stationFailures.failures) { saved, failures ->
        FavoritesUiState.Loaded(saved, failures.unavailableIds(clock.instant()))
    }.stateIn(viewModelScope, SharingStarted.Lazily, FavoritesUiState.Loading)

    private val mutableNotice = MutableStateFlow<FavoritesNotice?>(null)
    val notice: StateFlow<FavoritesNotice?> = mutableNotice.asStateFlow()

    fun onPlay(station: Station) {
        viewModelScope.launch { playStation(station) }
    }

    fun onRemove(station: Station) {
        viewModelScope.launch {
            val removed = favorites.remove(station.id) ?: return@launch
            mutableNotice.update { current ->
                val earlier = (current as? FavoritesNotice.Removed)?.favorites.orEmpty()
                FavoritesNotice.Removed(earlier + removed)
            }
        }
    }

    fun onUndo(notice: FavoritesNotice.Removed) {
        onNoticeDismiss(notice)
        viewModelScope.launch { favorites.add(notice.favorites) }
    }

    /** A newer notice stays. */
    fun onNoticeDismiss(notice: FavoritesNotice) {
        mutableNotice.compareAndSet(notice, null)
    }

    fun onExport(fileUri: String) {
        viewModelScope.launch {
            transfer.exportTo(fileUri)
                .onSuccess { mutableNotice.value = FavoritesNotice.Exported(it) }
                .onFailure { errors.report(AppError.EXPORT_FAILED) }
        }
    }

    fun onImport(fileUri: String) {
        viewModelScope.launch {
            transfer.importFrom(fileUri)
                .onSuccess { mutableNotice.value = FavoritesNotice.Imported(it) }
                .onFailure {
                    errors.report(
                        if (it is WrongFileException) AppError.IMPORT_WRONG_FILE else AppError.IMPORT_FAILED,
                    )
                }
        }
    }

    /** The device has no app to choose a file with. */
    fun onFilePickerMissing(isExport: Boolean) {
        errors.report(if (isExport) AppError.EXPORT_FAILED else AppError.IMPORT_FAILED)
    }
}
