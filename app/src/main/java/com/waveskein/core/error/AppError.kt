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
    EXPORT_FAILED(ErrorCategory.ERROR),
    IMPORT_FAILED(ErrorCategory.ERROR),
    IMPORT_WRONG_FILE(ErrorCategory.ERROR),
    STATION_HIDDEN(ErrorCategory.INFO),
    NO_APP_FOR_LINK(ErrorCategory.ERROR),
    PLAYER_UNAVAILABLE(ErrorCategory.CRITICAL),
}
