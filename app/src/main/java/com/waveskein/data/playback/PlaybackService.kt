package com.waveskein.data.playback

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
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
import com.waveskein.domain.repository.StationFailureRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
@AndroidEntryPoint
class PlaybackService : MediaSessionService() {
    @Inject
    lateinit var stationFailures: StationFailureRepository

    @Inject
    lateinit var network: AndroidNetworkMonitor

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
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
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        session = MediaSession.Builder(this, player)
            .setSessionActivity(openApp)
            .setCallback(SessionCallback(packageName))
            .setMediaButtonPreferences(listOf(stopButton()))
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onDestroy() {
        session?.run {
            player.release()
            release()
        }
        session = null
        scope.cancel()
        super.onDestroy()
    }

    private fun stopButton() = CommandButton.Builder(CommandButton.ICON_STOP)
        .setDisplayName(getString(R.string.stop))
        .setSessionCommand(STOP)
        .build()

    private fun createPlayer(retryPolicy: LiveStreamRetryPolicy): ExoPlayer {
        // Stations often redirect from HTTPS to HTTP and back.
        val http = DefaultHttpDataSource.Factory()
            .setUserAgent(USER_AGENT)
            .setAllowCrossProtocolRedirects(true)
        val sources = DefaultMediaSourceFactory(DefaultDataSource.Factory(this, http))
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

/** Unlike the player command, it also removes the station together with its notification. */
private val STOP = SessionCommand("com.waveskein.STOP", Bundle.EMPTY)

/** Lets other apps control playback, but only this app can choose what to play. */
@OptIn(UnstableApi::class)
private class SessionCallback(private val ownPackage: String) : MediaSession.Callback {
    override fun onConnectAsync(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
    ): ListenableFuture<ConnectionResult> {
        val commands = ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon().add(STOP).build()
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
        if (customCommand != STOP) return Futures.immediateFuture(SessionResult(SessionError.ERROR_NOT_SUPPORTED))
        session.player.stop()
        session.player.clearMediaItems()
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
