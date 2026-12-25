package com.waveskein.domain.repository

import kotlinx.coroutines.flow.Flow

interface DisclaimerRepository {
    /** False again when the text changes in a way that needs a new consent. */
    val isAccepted: Flow<Boolean>

    suspend fun accept()
}
