package com.waveskein.data.playback

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.waveskein.core.error.AppError
import com.waveskein.core.error.ErrorReporter
import com.waveskein.domain.model.PlaybackState
import com.waveskein.domain.model.PlaybackState.Status
import com.waveskein.domain.model.Station
import com.waveskein.domain.player.RadioPlayer
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.ExecutionException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import timber.log.Timber

/** Controls [PlaybackService] while the screen is visible. The service itself keeps playing without it. */
@Singleton
class Media3RadioPlayer @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val errors: ErrorReporter,
) : RadioPlayer,
    DefaultLifecycleObserver {
    private val mutableState = MutableStateFlow(PlaybackState())
    override val state: StateFlow<PlaybackState> = mutableState.asStateFlow()

    private var connection: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var pendingStation: Station? = null

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            mutableState.value = player.toPlaybackState()
        }
    }

    override fun onStart(owner: LifecycleOwner) {
        disconnect()
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        connection = future
        future.addListener({ onConnected(future) }, ContextCompat.getMainExecutor(context))
    }

    override fun onStop(owner: LifecycleOwner) = disconnect()

    override fun play(station: Station) {
        val player = controller
        if (player == null) {
            pendingStation = station
            return
        }
        player.setMediaItem(station.toMediaItem())
        player.prepare()
        player.play()
    }

    override fun togglePlayback() {
        val player = controller ?: return
        when (player.toPlaybackState().status) {
            Status.PLAYING, Status.BUFFERING -> player.pause()

            else -> {
                // Another app may be holding the sound, and only a new start asks for it again.
                if (player.playbackSuppressionReason != Player.PLAYBACK_SUPPRESSION_REASON_NONE) player.pause()
                player.prepare()
                player.play()
            }
        }
    }

    override fun stop() {
        pendingStation = null
        controller?.run {
            stop()
            clearMediaItems()
        }
    }

    private fun onConnected(future: ListenableFuture<MediaController>) {
        if (future !== connection) return
        val player = try {
            future.get()
        } catch (e: ExecutionException) {
            Timber.e(e, "Could not connect to the playback service")
            errors.report(AppError.PLAYER_UNAVAILABLE)
            return
        }
        controller = player
        player.addListener(listener)
        mutableState.value = player.toPlaybackState()
        pendingStation?.let(::play)
        pendingStation = null
    }

    private fun disconnect() {
        controller?.removeListener(listener)
        controller = null
        connection?.let(MediaController::releaseFuture)
        connection = null
    }
}

private fun Player.toPlaybackState(): PlaybackState {
    val item = currentMediaItem ?: return PlaybackState()
    val station = item.toStation()
    val isWaitingForSound = playWhenReady && playbackSuppressionReason == Player.PLAYBACK_SUPPRESSION_REASON_NONE
    return PlaybackState(
        station = station,
        trackTitle = item.mediaMetadata.title?.toString()?.takeIf { it != station.name },
        status = when {
            playerError != null -> Status.FAILED
            isPlaying -> Status.PLAYING
            isWaitingForSound -> Status.BUFFERING
            else -> Status.PAUSED
        },
    )
}
