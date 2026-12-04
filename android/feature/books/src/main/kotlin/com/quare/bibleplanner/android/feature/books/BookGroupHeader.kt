package com.quare.bibleplanner.android.feature.books

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.transition.TransitionScopes
import com.quare.bibleplanner.android.designsystem.transition.sharedElementOf
import com.quare.bibleplanner.core.books.presentation.model.BookGroup
import com.quare.bibleplanner.core.books.presentation.model.titleRes
import org.jetbrains.compose.resources.stringResource as sharedStringResource

@Composable
internal fun BookGroupHeader(
    group: BookGroup,
    transitionScopes: TransitionScopes?,
    modifier: Modifier = Modifier,
) {
    Text(
        text = sharedStringResource(group.titleRes),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .semantics { heading() }
            .sharedElementOf(
                transitionScopes = transitionScopes,
                key = "book-group-$group",
            ),
    )
}
