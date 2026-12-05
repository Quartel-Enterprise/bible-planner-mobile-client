package com.quare.bibleplanner.android.feature.books

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.transition.TransitionScopes
import com.quare.bibleplanner.feature.books.presentation.model.BookPresentationModel
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiEvent

private const val PROGRESS_SEPARATOR = " · "
private val rowMinHeight = 64.dp
private val statusTileSize = 40.dp
private val statusTileShape = RoundedCornerShape(12.dp)

@Composable
internal fun BookListItem(
    book: BookPresentationModel,
    searchQuery: String,
    shape: Shape,
    transitionScopes: TransitionScopes?,
    onEvent: (BooksUiEvent) -> Unit,
) {
    BookCard(
        book = book,
        shape = shape,
        transitionScopes = transitionScopes,
        onClick = { onEvent(BooksUiEvent.OnBookClick(book)) },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = rowMinHeight)
                .padding(
                    start = 16.dp,
                    top = 8.dp,
                    end = 8.dp,
                    bottom = 8.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            BookTypeIcon(
                book = book,
                transitionScopes = transitionScopes,
                iconSize = 20.dp,
                shape = statusTileShape,
                iconAlpha = 1f,
                modifier = Modifier.size(statusTileSize),
            )
            Column(modifier = Modifier.weight(1f)) {
                BookTitleText(
                    book = book,
                    searchQuery = searchQuery,
                    transitionScopes = transitionScopes,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BookProgressText(
                        book = book,
                        transitionScopes = transitionScopes,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        modifier = Modifier.clearAndSetSemantics {},
                        text = PROGRESS_SEPARATOR,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    BookPercentageText(
                        book = book,
                        transitionScopes = transitionScopes,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
                BookProgressIndicator(
                    book = book,
                    transitionScopes = transitionScopes,
                    height = 4.dp,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            BookFavoriteButton(
                book = book,
                transitionScopes = transitionScopes,
                onToggle = { onEvent(BooksUiEvent.OnToggleFavorite(book.id)) },
            )
        }
    }
}
