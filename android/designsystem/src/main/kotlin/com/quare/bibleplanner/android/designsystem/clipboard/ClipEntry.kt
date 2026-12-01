package com.quare.bibleplanner.android.designsystem.clipboard

import android.content.ClipData
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.toClipEntry

fun String.toClipEntry(): ClipEntry = ClipData.newPlainText(this, this).toClipEntry()
