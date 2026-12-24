package com.waveskein.presentation.stations

import com.waveskein.core.error.AppError
import com.waveskein.domain.model.Station

enum class NextPage { NONE, LOADING, FAILED }

sealed interface StationsUiState {
    data object Loading : StationsUiState

    data class Failed(val error: AppError) : StationsUiState

    data class Loaded(
        val stations: List<Station>,
        val pageCount: Int = 1,
        val nextPage: NextPage = NextPage.NONE,
        val unavailableIds: Set<String> = emptySet(),
        val favoriteIds: Set<String> = emptySet(),
    ) : StationsUiState
}
