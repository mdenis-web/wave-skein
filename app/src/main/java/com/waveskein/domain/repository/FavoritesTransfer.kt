package com.waveskein.domain.repository

/** Moves favorites to a file that the user keeps, and back. A file is given by its URI. */
interface FavoritesTransfer {
    /** Returns the number of saved stations. */
    suspend fun exportTo(fileUri: String): Result<Int>

    /** Adds stations and never changes the ones already saved. Fails with [WrongFileException] on a foreign file. */
    suspend fun importFrom(fileUri: String): Result<ImportResult>
}

/** [skipped] stations have no name or no valid address. */
data class ImportResult(val added: Int, val alreadySaved: Int, val skipped: Int)

class WrongFileException(message: String, cause: Throwable? = null) : Exception(message, cause)
