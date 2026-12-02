package com.quare.bibleplanner.core.chapterlistening.data.service

import com.quare.bibleplanner.core.chapterlistening.domain.model.AudioInterruptionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningRemoteCommand
import com.quare.bibleplanner.core.chapterlistening.domain.model.NowPlayingModel
import com.quare.bibleplanner.core.chapterlistening.domain.service.ListeningMediaSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import platform.MediaPlayer.MPNowPlayingInfoCenter
import platform.MediaPlayer.MPNowPlayingPlaybackStatePaused
import platform.MediaPlayer.MPNowPlayingPlaybackStatePlaying
import platform.MediaPlayer.MPNowPlayingPlaybackStateStopped

/*
 * Why: macOS has no audio session to activate or lose, and a Mac app keeps running in the background, so only the
 * Now Playing controls are left: the menu bar's Now Playing and the media keys, which the Mac shows from the playback
 * state the app sets, not from the playback rate alone as iOS does.
 */
internal class MacosListeningMediaSession : ListeningMediaSession {
    private val nowPlayingControls = NowPlayingControls()
    override val commands: Flow<ListeningRemoteCommand> = nowPlayingControls.commands
    override val interruptions: Flow<AudioInterruptionModel> = emptyFlow()

    private var isActive = false

    override fun requestActivation(): Boolean {
        if (!isActive) {
            nowPlayingControls.registerCommands()
            isActive = true
        }
        return true
    }

    override fun update(nowPlaying: NowPlayingModel) {
        nowPlayingControls.update(nowPlaying)
        MPNowPlayingInfoCenter.defaultCenter().playbackState = if (nowPlaying.isPlaying) {
            MPNowPlayingPlaybackStatePlaying
        } else {
            MPNowPlayingPlaybackStatePaused
        }
    }

    // Why: a chapter that never played has still published its Now Playing, which the Mac shows until cleared.
    override fun deactivate() {
        isActive = false
        nowPlayingControls.clear()
        MPNowPlayingInfoCenter.defaultCenter().playbackState = MPNowPlayingPlaybackStateStopped
    }
}
