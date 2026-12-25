package com.waveskein.domain.repository

import com.waveskein.domain.model.HiddenStations
import kotlinx.coroutines.flow.Flow

interface HiddenStationRepository {
    /** The last received list. It also works without a network. */
    val hidden: Flow<HiddenStations>

    /** Asks for a new list, but not more than once a day. */
    suspend fun refreshIfOld()
}
