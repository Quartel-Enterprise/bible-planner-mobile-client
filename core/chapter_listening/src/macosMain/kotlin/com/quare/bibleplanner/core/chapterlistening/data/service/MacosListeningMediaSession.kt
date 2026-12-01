package com.quare.bibleplanner.core.chapterlistening.data.service

import com.quare.bibleplanner.core.chapterlistening.domain.model.AudioInterruptionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningRemoteCommand
import com.quare.bibleplanner.core.chapterlistening.domain.model.NowPlayingModel
import com.quare.bibleplanner.core.chapterlistening.domain.service.ListeningMediaSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/*
 * Why: macOS has no audio session to activate or lose, and a Mac app keeps running in the background, so only the
 * Now Playing controls are left, which the native macOS app doesn't publish yet.
 */
internal class MacosListeningMediaSession : ListeningMediaSession {
    override val commands: Flow<ListeningRemoteCommand> = emptyFlow()
    override val interruptions: Flow<AudioInterruptionModel> = emptyFlow()

    override fun requestActivation(): Boolean = true

    override fun update(nowPlaying: NowPlayingModel) {}

    override fun deactivate() {}
}
