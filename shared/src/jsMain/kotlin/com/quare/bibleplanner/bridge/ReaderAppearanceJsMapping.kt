package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.feature.read.domain.model.ReaderFontSize

/*
 * Why: kept out of the @JsExport file, so the helper stays out of the library's exports. A size outside the reader's
 * range is null.
 */
internal fun Double.toReaderFontSize(): Float? = toFloat().takeIf { size ->
    size in
        ReaderFontSize.MIN..ReaderFontSize.MAX
}
