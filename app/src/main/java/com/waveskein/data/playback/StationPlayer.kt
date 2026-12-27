package com.waveskein.data.playback

import androidx.annotation.OptIn
import androidx.media3.common.ForwardingSimpleBasePlayer
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

/**
 * The player holds one station, so by itself it offers "Next" and "Previous" only for some streams.
 * Here both commands are always available and switch the station.
 */
@OptIn(UnstableApi::class)
internal class StationPlayer(player: Player, private val onSwitch: (isNext: Boolean) -> Unit) :
    ForwardingSimpleBasePlayer(player) {
    override fun getState(): State {
        val state = super.getState()
        val commands = state.availableCommands.buildUpon().addAll(*NEXT, *PREVIOUS).build()
        return state.buildUpon().setAvailableCommands(commands).build()
    }

    override fun handleSeek(mediaItemIndex: Int, positionMs: Long, seekCommand: Int): ListenableFuture<*> {
        if (seekCommand !in NEXT && seekCommand !in PREVIOUS) {
            return super.handleSeek(mediaItemIndex, positionMs, seekCommand)
        }
        onSwitch(seekCommand in NEXT)
        return Futures.immediateVoidFuture()
    }

    private companion object {
        val NEXT = intArrayOf(Player.COMMAND_SEEK_TO_NEXT, Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
        val PREVIOUS = intArrayOf(Player.COMMAND_SEEK_TO_PREVIOUS, Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
    }
}
