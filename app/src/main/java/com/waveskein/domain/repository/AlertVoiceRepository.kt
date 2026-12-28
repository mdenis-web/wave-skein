package com.waveskein.domain.repository

import com.waveskein.domain.model.AlertVoice
import kotlinx.coroutines.flow.Flow

interface AlertVoiceRepository {
    val voice: Flow<AlertVoice>

    suspend fun setVoice(voice: AlertVoice)
}
