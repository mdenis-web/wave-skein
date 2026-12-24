package com.waveskein.core.error

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/** Any layer reports an error here, and the main screen shows it. */
@Singleton
class ErrorReporter @Inject constructor() {
    private val channel = Channel<AppError>(Channel.BUFFERED)

    /** Errors reported before the screen appeared are delivered as well. */
    val errors: Flow<AppError> = channel.receiveAsFlow()

    fun report(error: AppError) {
        channel.trySend(error)
    }
}
