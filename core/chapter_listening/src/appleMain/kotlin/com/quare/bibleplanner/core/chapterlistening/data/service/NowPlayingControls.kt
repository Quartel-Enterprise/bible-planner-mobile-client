package com.quare.bibleplanner.core.chapterlistening.data.service

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningRemoteCommand
import com.quare.bibleplanner.core.chapterlistening.domain.model.NowPlayingModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import platform.Foundation.NSNumber
import platform.MediaPlayer.MPMediaItemPropertyAlbumTitle
import platform.MediaPlayer.MPMediaItemPropertyArtist
import platform.MediaPlayer.MPMediaItemPropertyPlaybackDuration
import platform.MediaPlayer.MPMediaItemPropertyTitle
import platform.MediaPlayer.MPNowPlayingInfoCenter
import platform.MediaPlayer.MPNowPlayingInfoPropertyElapsedPlaybackTime
import platform.MediaPlayer.MPNowPlayingInfoPropertyPlaybackRate
import platform.MediaPlayer.MPRemoteCommand
import platform.MediaPlayer.MPRemoteCommandCenter
import platform.MediaPlayer.MPRemoteCommandHandlerStatusSuccess
import kotlin.time.DurationUnit

/*
 * Why: iOS's lock screen and Control Center and the Mac's Now Playing and media keys read the same system info and
 * send the same remote commands, so both listening sessions publish the chapter through this one.
 */
internal class NowPlayingControls {
    private val commandChannel = Channel<ListeningRemoteCommand>(Channel.UNLIMITED)
    val commands: Flow<ListeningRemoteCommand> = commandChannel.receiveAsFlow()

    private val commandTargets = mutableListOf<Pair<MPRemoteCommand, Any>>()
    private var isPlaying = false

    fun registerCommands() {
        val center = MPRemoteCommandCenter.sharedCommandCenter()
        addTarget(center.playCommand) { ListeningRemoteCommand.Play }
        addTarget(center.pauseCommand) { ListeningRemoteCommand.Pause }
        addTarget(center.togglePlayPauseCommand) {
            if (isPlaying) ListeningRemoteCommand.Pause else ListeningRemoteCommand.Play
        }
        addTarget(center.nextTrackCommand) { ListeningRemoteCommand.NextVerse }
        addTarget(center.previousTrackCommand) { ListeningRemoteCommand.PreviousVerse }
    }

    fun update(nowPlaying: NowPlayingModel) {
        isPlaying = nowPlaying.isPlaying
        MPNowPlayingInfoCenter.defaultCenter().nowPlayingInfo = mapOf<Any?, Any?>(
            MPMediaItemPropertyTitle to
                (
                    nowPlaying.verseNumber?.let { number -> "${nowPlaying.chapterTitle}:$number" }
                        ?: nowPlaying.chapterTitle
                ),
            MPMediaItemPropertyArtist to nowPlaying.subtitle,
            MPMediaItemPropertyAlbumTitle to nowPlaying.chapterTitle,
            MPMediaItemPropertyPlaybackDuration to NSNumber(nowPlaying.time.total.toDouble(DurationUnit.SECONDS)),
            MPNowPlayingInfoPropertyElapsedPlaybackTime to
                NSNumber(nowPlaying.time.elapsed.toDouble(DurationUnit.SECONDS)),
            // Why: while the chapter loads nothing plays, so the system must not move its time forward.
            MPNowPlayingInfoPropertyPlaybackRate to
                NSNumber(if (nowPlaying.isPlaying && nowPlaying.isAudioLoaded) 1.0 else 0.0),
        )
    }

    fun clear() {
        commandTargets.forEach { (command, target) ->
            command.removeTarget(target)
            command.enabled = false
        }
        commandTargets.clear()
        MPNowPlayingInfoCenter.defaultCenter().nowPlayingInfo = null
    }

    private fun addTarget(
        command: MPRemoteCommand,
        createCommand: () -> ListeningRemoteCommand,
    ) {
        command.enabled = true
        val target = command.addTargetWithHandler { _ ->
            commandChannel.trySend(createCommand())
            MPRemoteCommandHandlerStatusSuccess
        }
        commandTargets += command to target
    }
}
