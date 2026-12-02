@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.model.font.ShareCardFont
import com.quare.bibleplanner.core.model.route.ShareVerseNavRoute
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.verse.share.presentation.ShareVerseViewModel
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardBackground
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardCustomColor
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareVerseUiEvent
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform

/*
 * Why: the share routes' arguments. Both the share sheet and the image composer it opens build ShareVerseViewModel
 * from a ShareVerseNavRoute, as their Compose entries do, so the presenter takes this object back and TypeScript never
 * builds a route itself.
 */
class JsShareVerseRoute internal constructor(
    internal val route: ShareVerseNavRoute,
)

// Why: a preset card background as CSS colors ("#RRGGBBAA"), name being the ShareCardBackground name ("VIOLET").
class JsShareCardBackground internal constructor(
    val name: String,
    val startColor: String,
    val endColor: String,
    val textColor: String,
    val subtitleColor: String,
)

/*
 * Why: TypeScript can't use the sealed ShareCardBackgroundUiModel, and its photo holds a Compose ImageBitmap, so the
 * card crosses as plain values the web draws itself: background is a preset's name ("VIOLET"), "custom" (customHue
 * and customLightness, at customSaturation) or "photo", and font the ShareCardFont name ("LORA"). backgrounds and
 * fonts list every preset and font in the order to show them. shareText (empty until the passage loads) and
 * imageFileName let the web call the browser's share straight from the click, which Safari requires, instead of
 * waiting for the ViewModel's action.
 */
class JsShareVerseState internal constructor(
    val quote: String,
    val reference: String,
    val versionAbbreviation: String,
    val shareText: String,
    val imageFileName: String,
    val background: String,
    val backgrounds: Array<JsShareCardBackground>,
    val customHue: Int,
    val customLightness: Int,
    val customSaturation: Double,
    val minCustomLightness: Int,
    val maxCustomLightness: Int,
    val isColorPickerOpen: Boolean,
    val font: String,
    val fonts: Array<String>,
    val isWatermarkShown: Boolean,
    val streakDays: Int,
    val isStreakShown: Boolean,
    val isProUser: Boolean,
    val isReady: Boolean,
)

/*
 * Why: a one-off ShareVerseUiAction as plain values: kind is "share_text" (text), "share_image" (text and the PNG's
 * imageBytes), "save_image" (imageBytes and fileName), "launch_photo_picker" or "photo_load_failed". The passage's
 * text is the same shareText the other UIs send.
 */
class JsShareVerseAction internal constructor(
    val kind: String,
    val text: String?,
    val imageBytes: ByteArray?,
    val fileName: String?,
)

/*
 * Why: the share sheet (ShareVerseNavRoute) and the image composer it opens (ShareVerseImageNavRoute), dialog routes
 * that each keep their own ShareVerseViewModel, as their Compose entries do. The composer's card is a Compose drawing
 * there, so the web draws it from the state's plain values and hands its PNG back through handleShareImageReady and
 * handleDownloadImageReady, which the ViewModel tracks and answers with the action that shares or saves it. The web
 * shares the text and the card from the click itself, so it leaves the "share_text" and "share_image" actions alone.
 */
class ShareVersePresenter(
    route: JsShareVerseRoute,
) {
    private val holder = ViewModelHolder(ShareVerseViewModel::class) {
        KoinPlatform.getKoin().get { parametersOf(route.route) }
    }

    // Why: built once, so each state keeps the same arrays and the web's effects keyed on them don't rerun every time.
    private val backgrounds = ShareCardBackground.entries.map { background -> background.toJs() }.toTypedArray()
    private val fonts = ShareCardFont.entries.map { font -> font.name }.toTypedArray()

    fun observeState(onChange: (JsShareVerseState) -> Unit): JsWatch {
        val imageFileName = holder.viewModel.imageFileName
        return holder.viewModel.stateWatcher.observeJs { state ->
            onChange(state.toJs(backgrounds, fonts, imageFileName))
        }
    }

    fun observeAction(onAction: (JsShareVerseAction) -> Unit): JsWatch =
        holder.viewModel.actionWatcher.observeJs { action -> onAction(action.toJs()) }

    fun handleShareAsTextClick() {
        send(ShareVerseUiEvent.OnShareAsTextClick)
    }

    fun handleShareAsImageClick() {
        send(ShareVerseUiEvent.OnShareAsImageClick)
    }

    // Why: a name that is no ShareCardBackground is ignored, as is a font name that is no ShareCardFont below.
    fun handleBackgroundClick(background: String) {
        val preset = ShareCardBackground.entries.firstOrNull { entry -> entry.name == background } ?: return
        send(ShareVerseUiEvent.OnBackgroundClick(preset))
    }

    fun handleFontClick(font: String) {
        val shareCardFont = ShareCardFont.entries.firstOrNull { entry -> entry.name == font } ?: return
        send(ShareVerseUiEvent.OnFontClick(shareCardFont))
    }

    fun handleCustomColorClick() {
        send(ShareVerseUiEvent.OnCustomColorClick)
    }

    // Why: sent on every slider step; a lightness out of the range (a stale render) is clamped like Compose's slider.
    fun handleCustomColorChange(
        hue: Int,
        lightness: Int,
    ) {
        send(
            ShareVerseUiEvent.OnCustomColorChange(
                hue = hue.coerceIn(0, FULL_TURN),
                lightness = lightness.coerceIn(ShareCardCustomColor.MIN_LIGHTNESS, ShareCardCustomColor.MAX_LIGHTNESS),
            ),
        )
    }

    fun handleStreakToggleClick() {
        send(ShareVerseUiEvent.OnStreakToggleClick)
    }

    fun handleWatermarkToggleClick() {
        send(ShareVerseUiEvent.OnWatermarkToggleClick)
    }

    // Why: the card's PNG, drawn and already shared by the web; the ViewModel tracks it ("share_image" goes unused here).
    fun handleShareImageReady(imageBytes: ByteArray) {
        send(ShareVerseUiEvent.OnShareImageReady(imageBytes))
    }

    // Why: the card's PNG, drawn by the web; the ViewModel answers with a "save_image" action.
    fun handleDownloadImageReady(imageBytes: ByteArray) {
        send(ShareVerseUiEvent.OnDownloadImageReady(imageBytes))
    }

    fun handleDismiss() {
        send(ShareVerseUiEvent.OnDismiss)
    }

    fun dispose() {
        holder.clear()
    }

    private fun send(event: ShareVerseUiEvent) {
        holder.viewModel.onEvent(event)
    }

    private companion object {
        const val FULL_TURN = 360
    }
}
