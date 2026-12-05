package com.quare.bibleplanner.android.designsystem.sheet

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

// Why: every sheet's action buttons share one height and label, so a change to them is made once.
val sheetActionButtonMinHeight = 56.dp
val sheetDismissButtonMinHeight = 48.dp

@Composable
fun SheetActionButtonText(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
    )
}
