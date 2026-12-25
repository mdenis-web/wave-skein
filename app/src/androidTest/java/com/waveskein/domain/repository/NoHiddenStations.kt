package com.waveskein.domain.repository

import com.waveskein.domain.model.HiddenStations
import kotlinx.coroutines.flow.flowOf

object NoHiddenStations : HiddenStationRepository {
    override val hidden = flowOf(HiddenStations())

    override suspend fun refreshIfOld() = Unit
}
