package com.quare.bibleplanner.core.chapterlistening.data.service

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.chapterlistening.domain.model.AudioInterruptionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningRemoteCommand
import com.quare.bibleplanner.core.chapterlistening.domain.model.NowPlayingModel
import com.quare.bibleplanner.core.chapterlistening.domain.service.ListeningMediaSession
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.AVAudioSessionInterruptionNotification
import platform.AVFAudio.AVAudioSessionInterruptionOptionKey
import platform.AVFAudio.AVAudioSessionInterruptionOptionShouldResume
import platform.AVFAudio.AVAudioSessionInterruptionTypeBegan
import platform.AVFAudio.AVAudioSessionInterruptionTypeEnded
import platform.AVFAudio.AVAudioSessionInterruptionTypeKey
import platform.AVFAudio.AVAudioSessionModeSpokenAudio
import platform.AVFAudio.AVAudioSessionRouteChangeNotification
import platform.AVFAudio.AVAudioSessionRouteChangeReasonKey
import platform.AVFAudio.AVAudioSessionRouteChangeReasonOldDeviceUnavailable
import platform.AVFAudio.AVAudioSessionSetActiveOptionNotifyOthersOnDeactivation
import platform.AVFAudio.setActive
import platform.Foundation.NSNotification
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSNumber
import platform.Foundation.NSOperationQueue
import platform.UIKit.UIApplication
import platform.UIKit.UIBackgroundTaskIdentifier
import platform.UIKit.UIBackgroundTaskInvalid
import platform.darwin.NSObjectProtocol

@OptIn(ExperimentalForeignApi::class)
internal class IosListeningMediaSession : ListeningMediaSession {
    private val nowPlayingControls = NowPlayingControls()
    override val commands: Flow<ListeningRemoteCommand> = nowPlayingControls.commands

    private val interruptionChannel = Channel<AudioInterruptionModel>(Channel.UNLIMITED)
    override val interruptions: Flow<AudioInterruptionModel> = interruptionChannel.receiveAsFlow()

    private val observers = mutableListOf<NSObjectProtocol>()
    private var isActive = false

    /*
     * Why: iOS suspends a background app once nothing plays, so while the next chapter is generated and
     * downloaded between chapters, with the screen locked, the session asks for time to finish loading it.
     */
    private var loadingTask: UIBackgroundTaskIdentifier = UIBackgroundTaskInvalid

    // Why: an interruption deactivates the session behind the app's back, so every start activates it again.
    override fun requestActivation(): Boolean {
        val audioSession = AVAudioSession.sharedInstance()
        audioSession.setCategory(
            category = AVAudioSessionCategoryPlayback,
            mode = AVAudioSessionModeSpokenAudio,
            options = 0u,
            error = null,
        )
        if (!audioSession.setActive(true, error = null)) {
            Logger.w { "Could not activate the audio session for chapter listening" }
            return false
        }
        if (!isActive) {
            nowPlayingControls.registerCommands()
            observeAudioSession(audioSession)
            isActive = true
        }
        return true
    }

    override fun update(nowPlaying: NowPlayingModel) {
        if (nowPlaying.isPlaying && !nowPlaying.isAudioLoaded) beginLoadingTask() else endLoadingTask()
        nowPlayingControls.update(nowPlaying)
    }

    override fun deactivate() {
        endLoadingTask()
        if (!isActive) return
        isActive = false
        nowPlayingControls.clear()
        observers.forEach(NSNotificationCenter.defaultCenter::removeObserver)
        observers.clear()
        AVAudioSession.sharedInstance().setActive(
            active = false,
            withOptions = AVAudioSessionSetActiveOptionNotifyOthersOnDeactivation,
            error = null,
        )
    }

    private fun beginLoadingTask() {
        if (loadingTask != UIBackgroundTaskInvalid) return
        loadingTask = UIApplication.sharedApplication.beginBackgroundTaskWithName(
            taskName = LOADING_TASK_NAME,
            expirationHandler = ::endLoadingTask,
        )
    }

    private fun endLoadingTask() {
        if (loadingTask == UIBackgroundTaskInvalid) return
        UIApplication.sharedApplication.endBackgroundTask(loadingTask)
        loadingTask = UIBackgroundTaskInvalid
    }

    private fun observeAudioSession(audioSession: AVAudioSession) {
        observers += NSNotificationCenter.defaultCenter.addObserverForName(
            name = AVAudioSessionInterruptionNotification,
            `object` = audioSession,
            queue = NSOperationQueue.mainQueue,
            usingBlock = ::onInterruption,
        )
        observers += NSNotificationCenter.defaultCenter.addObserverForName(
            name = AVAudioSessionRouteChangeNotification,
            `object` = audioSession,
            queue = NSOperationQueue.mainQueue,
            usingBlock = ::onRouteChange,
        )
    }

    private fun onInterruption(notification: NSNotification?) {
        val userInfo = notification?.userInfo
        val type = (userInfo?.get(AVAudioSessionInterruptionTypeKey) as? NSNumber)?.unsignedLongValue
        val options = (userInfo?.get(AVAudioSessionInterruptionOptionKey) as? NSNumber)?.unsignedLongValue ?: 0u
        val shouldResume = options and AVAudioSessionInterruptionOptionShouldResume != 0uL
        when {
            type == AVAudioSessionInterruptionTypeBegan -> interruptionChannel.trySend(AudioInterruptionModel.BEGAN)

            type == AVAudioSessionInterruptionTypeEnded && shouldResume ->
                interruptionChannel.trySend(AudioInterruptionModel.ENDED)
        }
    }

    // Why: unplugging headphones or losing Bluetooth must pause instead of reading out loud.
    private fun onRouteChange(notification: NSNotification?) {
        val reason = (notification?.userInfo?.get(AVAudioSessionRouteChangeReasonKey) as? NSNumber)?.unsignedLongValue
        if (reason == AVAudioSessionRouteChangeReasonOldDeviceUnavailable) {
            interruptionChannel.trySend(AudioInterruptionModel.PAUSE_REQUESTED)
        }
    }

    private companion object {
        const val LOADING_TASK_NAME = "ChapterListeningLoading"
    }
}
