package com.waveskein.data.favoritesfile

import android.content.ContentResolver
import android.content.Context
import androidx.core.net.toUri
import com.waveskein.domain.repository.FavoriteRepository
import com.waveskein.domain.repository.FavoritesTransfer
import com.waveskein.domain.repository.HiddenStationRepository
import com.waveskein.domain.repository.ImportResult
import com.waveskein.domain.repository.WrongFileException
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import timber.log.Timber

/** Works with files chosen in the system file picker, so the app needs no storage permission. */
class DocumentFavoritesTransfer @Inject constructor(
    @ApplicationContext context: Context,
    private val favorites: FavoriteRepository,
    private val hiddenStations: HiddenStationRepository,
    private val clock: Clock,
) : FavoritesTransfer {
    private val resolver: ContentResolver = context.contentResolver

    override suspend fun exportTo(fileUri: String): Result<Int> = accessFile {
        val saved = favorites.getAll()
        // "t" cuts the old content when an existing file is replaced.
        val output = resolver.openOutputStream(fileUri.toUri(), "wt") ?: throw IOException("Could not open the file")
        output.use { it.write(FavoritesFileFormat.encode(saved).encodeToByteArray()) }
        saved.size
    }

    override suspend fun importFrom(fileUri: String): Result<ImportResult> = accessFile {
        val input = resolver.openInputStream(fileUri.toUri()) ?: throw IOException("Could not open the file")
        val file = FavoritesFileFormat.decode(input.use { it.readLimited() }, clock.instant())
        val hidden = hiddenStations.hidden.first()
        val allowed = file.favorites.filterNot { hidden.hides(it.station) }
        val added = favorites.add(allowed)
        ImportResult(
            added = added,
            alreadySaved = allowed.size - added,
            skipped = file.skipped + file.favorites.size - allowed.size,
        )
    }

    private suspend fun <T> accessFile(action: suspend () -> T): Result<T> = withContext(Dispatchers.IO) {
        try {
            Result.success(action())
        } catch (e: IOException) {
            failure(e)
        } catch (e: WrongFileException) {
            failure(e)
        } catch (e: SecurityException) {
            failure(e)
        }
    }

    private fun <T> failure(e: Exception): Result<T> {
        Timber.w(e, "Could not use the favorites file")
        return Result.failure(e)
    }

    /** A wrong file, such as a video, must not fill the memory. */
    private fun InputStream.readLimited(): String {
        val content = ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (true) {
            val count = read(buffer)
            if (count < 0) return content.toString(Charsets.UTF_8.name())
            content.write(buffer, 0, count)
            if (content.size() > MAX_FILE_BYTES) throw WrongFileException("The file is too large")
        }
    }

    private companion object {
        const val MAX_FILE_BYTES = 5 * 1024 * 1024
    }
}
