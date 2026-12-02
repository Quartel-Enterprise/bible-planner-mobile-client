package com.quare.bibleplanner.feature.verse.share.presentation

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.books.domain.model.VersesShareContentModel
import com.quare.bibleplanner.core.books.domain.usecase.GetVersesShareContent
import com.quare.bibleplanner.core.image.MAX_AVATAR_SOURCE_BYTES
import com.quare.bibleplanner.core.image.ReadEncodedImage
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.font.ShareCardFont
import com.quare.bibleplanner.core.model.route.PaywallTeaserNavRoute
import com.quare.bibleplanner.core.model.route.PaywallTeaserReason
import com.quare.bibleplanner.core.model.route.ShareVerseImageNavRoute
import com.quare.bibleplanner.core.model.route.ShareVerseNavRoute
import com.quare.bibleplanner.core.plan.domain.usecase.GetReadingStreak
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObserveIsProUser
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardBackground
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardBackgroundUiModel
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardCustomColor
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareProOption
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareVerseUiAction
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareVerseUiEvent
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareVerseUiState
import com.quare.bibleplanner.ui.utils.observe
import com.quare.bibleplanner.ui.utils.presentation.TrackedViewModel
import io.github.vinceglb.filekit.PlatformFile
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ShareVerseViewModel internal constructor(
    private val getVersesShareContent: GetVersesShareContent,
    private val getReadingStreak: GetReadingStreak,
    private val readEncodedImage: ReadEncodedImage,
    val platform: Platform,
    private val navigator: Navigator,
    route: ShareVerseNavRoute,
    observeIsProUser: ObserveIsProUser,
    trackEvent: TrackEvent,
) : TrackedViewModel<ShareVerseUiEvent>(trackEvent) {
    private val bookId = BookId.valueOf(route.bookId)
    private val chapterNumber = route.chapterNumber
    private val verseNumbers = route.verseNumbers

    private var shareContent: VersesShareContentModel? = null
    private val isProUserFlow = observeIsProUser()
    private val defaultBackground = ShareCardBackgroundUiModel.Preset(ShareCardBackground.VIOLET)

    /*
     * Why: the name a saved card takes ("bible_planner_gen_3_1-2.png"). The web shares the card from the click itself,
     * before the ViewModel answers, so it reads the name up front for the shared file and its download fallback.
     */
    val imageFileName: String = listOf(
        FILE_NAME_PREFIX,
        bookId.name.lowercase(),
        chapterNumber,
        listOf(verseNumbers.min(), verseNumbers.max()).distinct().joinToString(separator = "-"),
    ).joinToString(separator = "_") + ".png"

    val uiState: StateFlow<ShareVerseUiState>
        field = MutableStateFlow(
            ShareVerseUiState(
                quote = "",
                reference = "",
                versionAbbreviation = "",
                shareText = "",
                background = defaultBackground,
                customColor = ShareCardCustomColor(
                    hue = DEFAULT_CUSTOM_HUE,
                    lightness = DEFAULT_CUSTOM_LIGHTNESS,
                ),
                isColorPickerOpen = false,
                font = ShareCardFont.LORA,
                isWatermarkShown = true,
                streakDays = 0,
                isStreakShown = false,
                isProUser = false,
                isReady = false,
            ),
        )

    val uiAction: SharedFlow<ShareVerseUiAction>
        field = MutableSharedFlow<ShareVerseUiAction>()

    // Why: SwiftUI can't collect a Flow; it observes the share sheet through these, built only when it asks for them.
    val stateWatcher: FlowWatcher<ShareVerseUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    val actionWatcher: FlowWatcher<ShareVerseUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    init {
        loadContent()
        loadStreak()
        observe(isProUserFlow, ::onProStatusChange)
    }

    override fun handleEvent(event: ShareVerseUiEvent) {
        when (event) {
            ShareVerseUiEvent.OnShareAsTextClick -> shareAsText()

            ShareVerseUiEvent.OnShareAsImageClick -> openImageComposer()

            is ShareVerseUiEvent.OnBackgroundClick -> changeBackground(
                ShareCardBackgroundUiModel.Preset(event.background),
            )

            is ShareVerseUiEvent.OnFontClick -> {
                uiState.update { it.copy(font = event.font) }
                trackStyleChange()
            }

            ShareVerseUiEvent.OnCustomColorClick -> toggleCustomColor()

            is ShareVerseUiEvent.OnCustomColorChange -> changeCustomColor(
                ShareCardCustomColor(
                    hue = event.hue,
                    lightness = event.lightness,
                ),
            )

            ShareVerseUiEvent.OnPhotoBackgroundClick -> openPhotoPicker()

            is ShareVerseUiEvent.OnPhotoPicked -> event.file?.let(::applyPhoto)

            ShareVerseUiEvent.OnPhotoDecodeFailed -> onPhotoDecodeFailed()

            ShareVerseUiEvent.OnStreakToggleClick -> toggleStreak()

            ShareVerseUiEvent.OnWatermarkToggleClick -> toggleWatermark()

            is ShareVerseUiEvent.OnShareImageReady -> shareImage(event.imageBytes)

            is ShareVerseUiEvent.OnDownloadImageReady -> saveImage(event.imageBytes)

            ShareVerseUiEvent.OnDismiss -> navigator.navigateBack()
        }
    }

    private fun loadContent() {
        viewModelScope.launch {
            val content = getVersesShareContent(
                bookId = bookId,
                chapterNumber = chapterNumber,
                verseNumbers = verseNumbers,
            ) ?: return@launch
            shareContent = content
            uiState.update {
                it.copy(
                    quote = content.text,
                    reference = content.reference,
                    versionAbbreviation = content.versionAbbreviation,
                    shareText = content.shareText,
                    isReady = true,
                )
            }
        }
    }

    // Why: the streak is a garnish on the card, so a failure just leaves its toggle hidden.
    private fun loadStreak() {
        viewModelScope.launch {
            suspendRunCatching { getReadingStreak() }.onSuccess { streakDays ->
                uiState.update { it.copy(streakDays = streakDays) }
            }
        }
    }

    private fun shareAsText() {
        val content = shareContent ?: return
        trackShared(FORMAT_TEXT)
        viewModelScope.launch {
            uiAction.emit(ShareVerseUiAction.ShareText(content))
        }
    }

    private fun openImageComposer() {
        trackEvent(
            name = AnalyticsEventNames.VERSE_SHARE_IMAGE_OPENED,
            params = mapOf(AnalyticsParams.VERSE_COUNT to verseNumbers.size),
        )
        navigator.navigate(
            ShareVerseImageNavRoute(
                bookId = bookId.name,
                chapterNumber = chapterNumber,
                verseNumbers = verseNumbers,
            ),
        )
    }

    private fun changeBackground(background: ShareCardBackgroundUiModel) {
        uiState.update {
            it.copy(
                background = background,
                isColorPickerOpen = false,
            )
        }
        trackStyleChange()
    }

    // Why: a Pro choice made before Pro ended must not keep sharing for free, so they fall back to the free card.
    private fun onProStatusChange(isPro: Boolean) {
        uiState.update { state ->
            if (isPro) {
                state.copy(isProUser = true)
            } else {
                state.copy(
                    isProUser = false,
                    isWatermarkShown = true,
                    isColorPickerOpen = false,
                    background = state.background.takeIf { it is ShareCardBackgroundUiModel.Preset }
                        ?: defaultBackground,
                )
            }
        }
    }

    // Why: until the Pro status loads the UI state reads as free, so gated taps wait for the real status.
    private fun runIfPro(
        option: ShareProOption,
        action: () -> Unit,
    ) {
        viewModelScope.launch {
            if (isProUserFlow.first()) action() else openProPaywall(option)
        }
    }

    private fun toggleCustomColor() {
        runIfPro(ShareProOption.CUSTOM_COLOR, ::applyCustomColorToggle)
    }

    private fun applyCustomColorToggle() {
        val state = uiState.value
        val isOpen = !state.isColorPickerOpen
        uiState.update {
            it.copy(
                background = ShareCardBackgroundUiModel.Custom(it.customColor),
                isColorPickerOpen = isOpen,
            )
        }
        trackEvent(
            name = AnalyticsEventNames.VERSE_SHARE_COLOR_PICKER_TOGGLED,
            params = mapOf(AnalyticsParams.IS_OPEN to isOpen),
        )
        if (state.background !is ShareCardBackgroundUiModel.Custom) {
            trackStyleChange()
        }
    }

    // Why: Pro can expire while the picker is open, so a stale slider drag must not restyle the card.
    private fun changeCustomColor(color: ShareCardCustomColor) {
        if (!uiState.value.isProUser) return
        uiState.update {
            it.copy(
                customColor = color,
                background = ShareCardBackgroundUiModel.Custom(color),
            )
        }
    }

    private fun openPhotoPicker() {
        runIfPro(ShareProOption.PHOTO, ::launchPhotoPicker)
    }

    private fun launchPhotoPicker() {
        trackEvent(
            name = AnalyticsEventNames.VERSE_SHARE_PHOTO_PICKER_OPENED,
            params = emptyMap(),
        )
        viewModelScope.launch {
            uiAction.emit(ShareVerseUiAction.LaunchPhotoPicker)
        }
    }

    private fun applyPhoto(file: PlatformFile) {
        viewModelScope.launch {
            if (!isProUserFlow.first()) return@launch
            readEncodedImage(
                file = file,
                maxSizeBytes = MAX_PHOTO_SOURCE_BYTES,
            ).onSuccess { image -> changeBackground(ShareCardBackgroundUiModel.Photo(image)) }
                .onFailure { uiAction.emit(ShareVerseUiAction.NotifyPhotoLoadFailed) }
        }
    }

    // Why: the header read but the pixels didn't, so the card falls back to the free default instead of a blank photo.
    private fun onPhotoDecodeFailed() {
        if (uiState.value.background !is ShareCardBackgroundUiModel.Photo) return
        uiState.update { it.copy(background = defaultBackground) }
        viewModelScope.launch {
            uiAction.emit(ShareVerseUiAction.NotifyPhotoLoadFailed)
        }
    }

    private fun toggleStreak() {
        val isShown = !uiState.value.isStreakShown
        uiState.update { it.copy(isStreakShown = isShown) }
        trackEvent(
            name = AnalyticsEventNames.VERSE_SHARE_STREAK_TOGGLED,
            params = mapOf(
                AnalyticsParams.IS_ENABLED to isShown,
                AnalyticsParams.STREAK_DAYS to uiState.value.streakDays,
            ),
        )
    }

    private fun toggleWatermark() {
        runIfPro(ShareProOption.WATERMARK, ::applyWatermarkToggle)
    }

    private fun applyWatermarkToggle() {
        val isShown = !uiState.value.isWatermarkShown
        uiState.update { it.copy(isWatermarkShown = isShown) }
        trackEvent(
            name = AnalyticsEventNames.VERSE_SHARE_WATERMARK_TOGGLED,
            params = mapOf(AnalyticsParams.IS_ENABLED to isShown),
        )
    }

    private fun openProPaywall(option: ShareProOption) {
        trackEvent(
            name = AnalyticsEventNames.VERSE_SHARE_PRO_OPTION_LOCKED_CLICKED,
            params = mapOf(AnalyticsParams.OPTION to option.key),
        )
        navigator.navigate(PaywallTeaserNavRoute(PaywallTeaserReason.SHARE_IMAGE_STYLE))
    }

    private fun shareImage(imageBytes: ByteArray) {
        val content = shareContent ?: return
        trackShared(FORMAT_IMAGE)
        viewModelScope.launch {
            uiAction.emit(
                ShareVerseUiAction.ShareImage(
                    content = content,
                    imageBytes = imageBytes,
                ),
            )
        }
    }

    private fun saveImage(imageBytes: ByteArray) {
        trackEvent(
            name = AnalyticsEventNames.VERSE_SHARE_IMAGE_DOWNLOADED,
            params = mapOf(AnalyticsParams.VERSE_COUNT to verseNumbers.size),
        )
        viewModelScope.launch {
            uiAction.emit(
                ShareVerseUiAction.SaveImage(
                    imageBytes = imageBytes,
                    fileName = imageFileName,
                ),
            )
        }
    }

    private fun trackShared(format: String) {
        trackEvent(
            name = AnalyticsEventNames.VERSE_SHARED,
            params = mapOf(
                AnalyticsParams.FORMAT to format,
                AnalyticsParams.VERSE_COUNT to verseNumbers.size,
            ),
        )
    }

    private fun trackStyleChange() {
        val state = uiState.value
        trackEvent(
            name = AnalyticsEventNames.VERSE_SHARE_STYLE_CHANGED,
            params = mapOf(
                AnalyticsParams.BACKGROUND to state.background.analyticsKey,
                AnalyticsParams.FONT to state.font.name.lowercase(),
            ),
        )
    }

    private companion object {
        const val FORMAT_TEXT = "text"
        const val FORMAT_IMAGE = "image"
        const val FILE_NAME_PREFIX = "bible_planner"
        const val DEFAULT_CUSTOM_HUE = 265
        const val DEFAULT_CUSTOM_LIGHTNESS = 42

        // Why: the picked photo's bytes stay in the state while the composer is open, so it gets the profile photo's cap.
        const val MAX_PHOTO_SOURCE_BYTES = MAX_AVATAR_SOURCE_BYTES.toLong()
    }
}
