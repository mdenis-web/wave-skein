package com.waveskein.core.error

enum class ErrorCategory {
    /** The app works, the user only needs to know. */
    INFO,

    /** One action failed. */
    ERROR,

    /** The app cannot do its job. */
    CRITICAL,
}

enum class AppError(val category: ErrorCategory) {
    NO_CONNECTION(ErrorCategory.INFO),
    DIRECTORY_UNAVAILABLE(ErrorCategory.ERROR),
    STATION_UNAVAILABLE(ErrorCategory.ERROR),
    PLAYER_UNAVAILABLE(ErrorCategory.CRITICAL),
}
