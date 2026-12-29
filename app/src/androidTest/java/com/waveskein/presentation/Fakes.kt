package com.waveskein.presentation

import com.waveskein.core.error.ErrorReporter
import com.waveskein.domain.model.AlertVoice
import com.waveskein.domain.model.AppLanguage
import com.waveskein.domain.model.AppTheme
import com.waveskein.domain.model.CatalogSettings
import com.waveskein.domain.model.Favorite
import com.waveskein.domain.model.HiddenStations
import com.waveskein.domain.model.PlaybackState
import com.waveskein.domain.model.Station
import com.waveskein.domain.model.StationFailure
import com.waveskein.domain.model.StationPage
import com.waveskein.domain.model.StationQuery
import com.waveskein.domain.player.RadioPlayer
import com.waveskein.domain.repository.AlertVoiceRepository
import com.waveskein.domain.repository.AppearanceRepository
import com.waveskein.domain.repository.CacheRepository
import com.waveskein.domain.repository.CatalogSettingsRepository
import com.waveskein.domain.repository.CrashLogRepository
import com.waveskein.domain.repository.CrashRecord
import com.waveskein.domain.repository.ErrorLogRepository
import com.waveskein.domain.repository.ErrorRecord
import com.waveskein.domain.repository.FavoriteRepository
import com.waveskein.domain.repository.HiddenStationRepository
import com.waveskein.domain.repository.SearchHistoryRepository
import com.waveskein.domain.repository.StationFailureRepository
import com.waveskein.domain.repository.StationRepository
import com.waveskein.presentation.report.ReportViewModel
import com.waveskein.presentation.settings.SettingsViewModel
import java.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeStations(private val stations: List<Station>) : StationRepository {
    override suspend fun search(query: StationQuery, page: Int) =
        Result.success(StationPage(query.applyTo(stations), hasMore = false))

    override suspend fun searchSaved(query: StationQuery) = query.applyTo(stations)

    override suspend fun searchOffline(query: StationQuery) = searchSaved(query)

    override suspend fun updateOfflineCopy() = false

    override suspend fun reportClick(stationId: String) = Unit
}

class FakeCatalogSettings : CatalogSettingsRepository {
    private var settings = CatalogSettings()

    override suspend fun load() = settings

    override suspend fun save(settings: CatalogSettings) {
        this.settings = settings
    }
}

class FakeFavorites : FavoriteRepository {
    private val saved = MutableStateFlow(emptyList<Station>())
    override val favorites = saved.map { it }

    override suspend fun toggle(station: Station) {
        saved.value = if (station in saved.value) saved.value - station else saved.value + station
    }

    override suspend fun getAll() = saved.value.map { Favorite(it, Instant.EPOCH) }

    override suspend fun remove(stationId: String) = null

    override suspend fun add(favorites: List<Favorite>) = 0
}

class FakeHiddenStations : HiddenStationRepository {
    override val hidden = MutableStateFlow(HiddenStations())

    override suspend fun refreshIfOld() = Unit
}

class FakeFailures : StationFailureRepository {
    override val failures = MutableStateFlow(emptyMap<String, StationFailure>())

    override suspend fun recordFailure(stationId: String) = Unit

    override suspend fun recordSuccess(stationId: String) = Unit

    override suspend fun clear() = Unit
}

class FakeHistory(vararg queries: String) : SearchHistoryRepository {
    override val queries = MutableStateFlow(queries.toList())

    override suspend fun add(query: String) {
        queries.value += query
    }

    override suspend fun remove(query: String) {
        queries.value -= query
    }

    override suspend fun clear() {
        queries.value = emptyList()
    }
}

class FakePlayer : RadioPlayer {
    override val state = MutableStateFlow(PlaybackState())

    override fun play(station: Station) {
        state.value = PlaybackState(station, status = PlaybackState.Status.PLAYING)
    }

    override fun togglePlayback() = Unit

    override fun stop() = Unit
}

fun fakeSettings() = SettingsViewModel(
    appearance = NoAppearance,
    alertVoices = FakeAlertVoice(),
    cache = NoCache,
    history = FakeHistory("jazz"),
    network = { true },
    errors = ErrorReporter(),
)

fun fakeReports() = ReportViewModel(NoErrors, NoCrashes, ErrorReporter())

private object NoAppearance : AppearanceRepository {
    override val theme = MutableStateFlow(AppTheme.SYSTEM)

    override fun setTheme(theme: AppTheme) = Unit

    override val isAutoRotated = MutableStateFlow(false)

    override fun setAutoRotated(isAutoRotated: Boolean) = Unit

    override fun language() = AppLanguage.SYSTEM

    override fun setLanguage(language: AppLanguage) = Unit
}

private class FakeAlertVoice : AlertVoiceRepository {
    override val voice = MutableStateFlow(AlertVoice.FEMALE)

    override suspend fun setVoice(voice: AlertVoice) {
        this.voice.value = voice
    }
}

private object NoCache : CacheRepository {
    override suspend fun sizeBytes() = 100L

    override suspend fun clear() = Unit
}

private object NoErrors : ErrorLogRepository {
    override suspend fun getAll() = emptyList<ErrorRecord>()

    override suspend fun add(type: String, stationId: String?) = Unit

    override suspend fun clear() = Unit
}

private object NoCrashes : CrashLogRepository {
    override suspend fun getAll() = emptyList<CrashRecord>()

    override suspend fun takeNew() = false

    override suspend fun clear() = Unit
}
