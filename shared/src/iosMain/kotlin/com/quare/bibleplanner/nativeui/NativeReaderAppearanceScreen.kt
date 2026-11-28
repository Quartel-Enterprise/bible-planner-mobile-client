package com.quare.bibleplanner.nativeui

import com.quare.bibleplanner.feature.read.domain.model.ReaderFontSize
import com.quare.bibleplanner.feature.read.domain.model.ReaderRulerLines

/*
 * Why: the focused verse option shows only on wide layouts, decided by the shared root's width (LocalIsWideLayout),
 * which a UIKit sheet can't measure, so NativeSheetContent hands it over. It inherits NativeSheetScreen's members too,
 * so it can't be a fun interface; the ktlint rule only counts its own.
 */
@Suppress("ktlint:quare:fun-interface-required")
interface NativeReaderAppearanceScreen : NativeSheetScreen {
    fun onWideLayoutChange(isWide: Boolean)
}

/*
 * Why: the sheet's sliders and stepper use the shared limits; constants named MIN and MAX would clash with the
 * Objective-C macros of the same names in the framework header, so Swift reads them from here.
 */
object NativeReaderAppearanceLimits {
    val minFontSize: Float = ReaderFontSize.MIN
    val maxFontSize: Float = ReaderFontSize.MAX
    val fontSizeStep: Float = ReaderFontSize.STEP
    val minRulerLines: Int = ReaderRulerLines.MIN
    val maxRulerLines: Int = ReaderRulerLines.MAX
}
