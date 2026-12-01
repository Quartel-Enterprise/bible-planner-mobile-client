package com.quare.bibleplanner.core.chapterlistening.di

import com.quare.bibleplanner.core.chapterlistening.data.model.ChapterAudioCacheDirectory
import com.quare.bibleplanner.core.chapterlistening.data.service.AppleChapterAudioPlayer
import com.quare.bibleplanner.core.chapterlistening.data.service.MacosListeningMediaSession
import com.quare.bibleplanner.core.chapterlistening.domain.service.ChapterAudioPlayer
import com.quare.bibleplanner.core.chapterlistening.domain.service.ListeningMediaSession
import com.quare.bibleplanner.core.utils.resolveAppCacheDirectory
import kotlinx.io.files.Path
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

internal actual val platformChapterListeningModule: Module = module {
    single { ChapterAudioCacheDirectory(Path(resolveAppCacheDirectory(), CHAPTER_AUDIO_DIRECTORY)) }
    singleOf(::AppleChapterAudioPlayer).bind<ChapterAudioPlayer>()
    singleOf(::MacosListeningMediaSession).bind<ListeningMediaSession>()
}
