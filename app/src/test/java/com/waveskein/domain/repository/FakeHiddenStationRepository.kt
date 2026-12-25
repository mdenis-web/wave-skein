package com.waveskein.domain.repository

import com.waveskein.domain.model.HiddenStations
import kotlinx.coroutines.flow.MutableStateFlow

class FakeHiddenStationRepository : HiddenStationRepository {
    override val hidden = MutableStateFlow(HiddenStations())

    override suspend fun refreshIfOld() = Unit
}
