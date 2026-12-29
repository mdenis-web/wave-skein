package com.waveskein.data.favoritesfile

import android.content.Context
import androidx.core.net.toUri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.waveskein.data.local.FavoritesDatabase
import com.waveskein.data.local.RoomFavoriteRepository
import com.waveskein.domain.model.Station
import com.waveskein.domain.repository.ImportResult
import com.waveskein.domain.repository.NoHiddenStations
import com.waveskein.domain.repository.WrongFileException
import java.io.File
import java.io.IOException
import java.time.Clock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DocumentFavoritesTransferTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database = Room.inMemoryDatabaseBuilder(context, FavoritesDatabase::class.java).build()
    private val favorites = RoomFavoriteRepository(database.favorites(), Clock.systemUTC(), NoHiddenStations)
    private val transfer = DocumentFavoritesTransfer(context, favorites, NoHiddenStations, Clock.systemUTC())
    private val file = File(context.cacheDir, "favorites-test.json")
    private val uri = file.toUri().toString()
    private val jazz = Station("a", "Джаз", "http://a", tags = listOf("jazz"))
    private val rock = Station("b", "Rock", "http://b")

    @After
    fun tearDown() {
        database.close()
        file.delete()
    }

    @Test
    fun exportedStationsAreImportedBack() = runTest {
        // The old content is longer than the new one and must not remain at the end.
        file.writeText("x".repeat(100_000))
        favorites.toggle(jazz)
        favorites.toggle(rock)
        assertEquals(2, transfer.exportTo(uri).getOrThrow())

        favorites.remove(jazz.id)

        assertEquals(ImportResult(added = 1, alreadySaved = 1, skipped = 0), transfer.importFrom(uri).getOrThrow())
        assertEquals(setOf(jazz, rock), favorites.favorites.first().toSet())
    }

    @Test
    fun stationForAdultsIsNotImported() = runTest {
        favorites.toggle(jazz)
        favorites.toggle(rock.copy(tags = listOf("Explicit")))
        transfer.exportTo(uri).getOrThrow()
        favorites.remove(jazz.id)
        favorites.remove(rock.id)

        assertEquals(ImportResult(added = 1, alreadySaved = 0, skipped = 1), transfer.importFrom(uri).getOrThrow())
        assertEquals(listOf(jazz.id), favorites.getAll().map { it.station.id })
    }

    @Test
    fun wrongAndMissingFilesAreReported() = runTest {
        assertTrue(transfer.importFrom(uri).exceptionOrNull() is IOException)

        file.writeText("not json")
        assertTrue(transfer.importFrom(uri).exceptionOrNull() is WrongFileException)

        file.writeBytes(ByteArray(6 * 1024 * 1024))
        assertTrue(transfer.importFrom(uri).exceptionOrNull() is WrongFileException)
    }
}
