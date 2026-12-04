package com.quare.bibleplanner.android.feature.books

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun BooksSectionTitleText(
    text: String,
    modifier: Modifier = Modifier,
    textModifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        // Why: textModifier comes after the padding, so a shared element on the title follows the words alone.
        modifier = modifier
            .padding(horizontal = 8.dp)
            .semantics { heading() }
            .then(textModifier),
    )
}
