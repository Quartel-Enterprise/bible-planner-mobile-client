package com.quare.bibleplanner.ui.icons

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter

// Why: the macOS app draws its SF Symbols in SwiftUI, so the shared Compose screens it never shows keep Material's.
@Composable
actual fun rememberAppIconPainter(icon: AppIcon): Painter = rememberVectorPainter(icon.material())
