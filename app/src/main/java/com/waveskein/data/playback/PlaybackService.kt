package com.waveskein.data.playback

import android.app.ActivityManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSession.ConnectionResult
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.waveskein.MainActivity
import com.waveskein.R
import com.waveskein.data.USER_AGENT
import com.waveskein.data.appearance.withAppLanguage
import com.waveskein.data.network.AndroidNetworkMonitor
import com.waveskein.domain.repository.AlertVoiceRepository
import com.waveskein.domain.repository.FavoriteRepository
import com.waveskein.domain.repository.StationFailureRepository
import com.waveskein.domain.repository.StationRepository
import com.waveskein.domain.usecase.FindNeighborStation
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@OptIn(UnstableApi::class)
@AndroidEntryPoint
class PlaybackService : MediaSessionService() {
    @Inject
    lateinit var stationFailures: StationFailureRepository

    @Inject
    lateinit var network: AndroidNetworkMonitor

    @Inject
    lateinit var favorites: FavoriteRepository

    @Inject
    lateinit var stations: StationRepository

    @Inject
    lateinit var findNeighborStation: FindNeighborStation

    @Inject
    lateinit var alertVoice: AlertVoiceRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val switching = Mutex()
    private var session: MediaSession? = null

    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(newBase.withAppLanguage())

    override fun onCreate() {
        super.onCreate()
        val retryPolicy = LiveStreamRetryPolicy()
        val player = createPlayer(retryPolicy)
        val listener = LiveStreamListener(
            player = player,
            retryPolicy = retryPolicy,
            onStarted = { id -> scope.launch { stationFailures.recordSuccess(id) } },
            onStartFailed = { id ->
                // Without internet access every station fails, and that says nothing about the station.
                if (network.isOnline()) scope.launch { stationFailures.recordFailure(id) }
            },
        )
        player.addListener(listener)
        scope.launch { network.onlineNetworks.collect { listener.onNetworkReturned() } }
        announceConnection(player)
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val sessionPlayer = StationPlayer(player) { isNext -> scope.launch { switchStation(player, isNext) } }
        val callback = SessionCallback(
            ownPackage = packageName,
            onStop = ::closeApp,
            onFavorite = { item -> scope.launch { favorites.toggle(item.toStation()) } },
        )
        val newSession = MediaSession.Builder(this, sessionPlayer)
            .setSessionActivity(openApp)
            .setCallback(callback)
            .setMediaButtonPreferences(buttons(isFavorite = false))
            .build()
        session = newSession
        scope.launch { showFavoriteMark(player, newSession) }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onDestroy() {
        // First, because the voice alert still needs the player to finish.
        scope.cancel()
        session?.run {
            player.release()
            release()
        }
        session = null
        super.onDestroy()
    }

    private suspend fun switchStation(player: Player, isNext: Boolean) = switching.withLock {
        val current = player.currentMediaItem ?: return@withLock
        val station = findNeighborStation(current.mediaId, isNext) ?: return@withLock
        // The user may have stopped the radio while the list was loading.
        if (player.currentMediaItem == null) return@withLock
        player.setMediaItem(station.toMediaItem().toPlayable())
        player.prepare()
        player.play()
        scope.launch { stations.reportClick(station.id) }
    }

    private fun announceConnection(player: Player) {
        val announcer = ConnectionAnnouncer(
            scope = scope,
            isOnline = network::isOnline,
            voice = { alertVoice.voice.first() },
            say = { voice, announcement -> say(voice, announcement) },
            setMuted = { isMuted -> player.volume = if (isMuted) 0f else 1f },
        )
        player.addListener(
            object : Player.Listener {
                override fun onEvents(player: Player, events: Player.Events) =
                    announcer.onRadioChange(player.currentMediaItem?.mediaId, player.sound())
            },
        )
    }

    private suspend fun showFavoriteMark(player: Player, session: MediaSession) {
        val stationId = MutableStateFlow(player.currentMediaItem?.mediaId)
        player.addListener(
            object : Player.Listener {
                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    stationId.value = mediaItem?.mediaId
                }
            },
        )
        combine(stationId, favorites.favorites) { id, saved -> saved.any { it.id == id } }
            .distinctUntilChanged()
            .collect { session.setMediaButtonPreferences(buttons(it)) }
    }

    private fun closeApp() {
        getSystemService(ActivityManager::class.java).appTasks.forEach { it.finishAndRemoveTask() }
        pauseAllPlayersAndStopSelf()
    }

    /**
     * The system puts them on the sides of "Previous", "Pause" and "Next", so two of them keep the row in balance.
     * The usual icons are larger than the system ones, so these are drawn in the size of "Previous" and "Next".
     */
    private fun buttons(isFavorite: Boolean) = listOf(
        CommandButton.Builder(CommandButton.ICON_STOP)
            .setCustomIconResId(R.drawable.ic_notification_stop)
            .setDisplayName(getString(R.string.stop))
            .setSessionCommand(STOP)
            .build(),
        CommandButton.Builder(if (isFavorite) CommandButton.ICON_HEART_FILLED else CommandButton.ICON_HEART_UNFILLED)
            .setCustomIconResId(
                if (isFavorite) R.drawable.ic_notification_favorite_filled else R.drawable.ic_notification_favorite,
            )
            .setDisplayName(getString(if (isFavorite) R.string.favorite_remove else R.string.favorite_add))
            .setSessionCommand(FAVORITE)
            .build(),
    )

    private fun createPlayer(retryPolicy: LiveStreamRetryPolicy): ExoPlayer {
        // Stations often redirect from HTTPS to HTTP and back.
        val http = DefaultHttpDataSource.Factory()
            .setUserAgent(USER_AGENT)
            .setAllowCrossProtocolRedirects(true)
        val sources = DefaultMediaSourceFactory(DefaultDataSource.Factory(this, http), LiveAdtsExtractor.Factory)
            .setLoadErrorHandlingPolicy(retryPolicy)
        val music = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()
        return ExoPlayer.Builder(this, sources)
            .setAudioAttributes(music, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
    }
}

private fun Player.sound(): RadioSound = when {
    isPlaying -> RadioSound.PLAYING
    !playWhenReady || playbackSuppressionReason != Player.PLAYBACK_SUPPRESSION_REASON_NONE -> RadioSound.IDLE
    playbackState == Player.STATE_BUFFERING -> RadioSound.WAITING
    else -> RadioSound.IDLE
}

/** Unlike the player command, it also removes the notification and closes the app. */
private val STOP = SessionCommand("com.waveskein.STOP", Bundle.EMPTY)

/** Adds the station to favorites or removes it. */
private val FAVORITE = SessionCommand("com.waveskein.FAVORITE", Bundle.EMPTY)

/** Lets other apps control playback, but only this app can choose what to play. */
@OptIn(UnstableApi::class)
private class SessionCallback(
    private val ownPackage: String,
    private val onStop: () -> Unit,
    private val onFavorite: (MediaItem) -> Unit,
) : MediaSession.Callback {
    override fun onConnectAsync(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
    ): ListenableFuture<ConnectionResult> {
        val commands = ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon().add(STOP).add(FAVORITE).build()
        return Futures.immediateFuture(
            ConnectionResult.AcceptedResultBuilder(session, controller).setAvailableSessionCommands(commands).build(),
        )
    }

    override fun onCustomCommand(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
        customCommand: SessionCommand,
        args: Bundle,
    ): ListenableFuture<SessionResult> {
        when (customCommand) {
            STOP -> {
                session.player.stop()
                session.player.clearMediaItems()
                onStop()
            }

            FAVORITE -> session.player.currentMediaItem?.let(onFavorite)

            else -> return Futures.immediateFuture(SessionResult(SessionError.ERROR_NOT_SUPPORTED))
        }
        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
    }

    override fun onAddMediaItems(
        mediaSession: MediaSession,
        controller: MediaSession.ControllerInfo,
        mediaItems: List<MediaItem>,
    ): ListenableFuture<List<MediaItem>> = if (controller.packageName == ownPackage) {
        Futures.immediateFuture(mediaItems.map { it.toPlayable() })
    } else {
        Futures.immediateFailedFuture(UnsupportedOperationException())
    }
}
