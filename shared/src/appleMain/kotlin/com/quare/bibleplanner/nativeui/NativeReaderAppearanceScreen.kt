package com.quare.bibleplanner.nativeui

import com.quare.bibleplanner.feature.read.domain.model.ReaderFontSize
import com.quare.bibleplanner.feature.read.domain.model.ReaderRulerLines

// Why: the focused verse option shows only on wide layouts, so NativeSheetContent hands the sheet the root's width.
interface NativeReaderAppearanceScreen :
    NativeSheetScreen,
    NativeWideLayoutAware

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
