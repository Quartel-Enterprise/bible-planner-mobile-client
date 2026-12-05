package com.quare.bibleplanner.android.feature.books

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
    BooksSectionTitleText(
        text = sharedStringResource(group.titleRes),
        modifier = modifier,
        textModifier = Modifier.sharedElementOf(
            transitionScopes = transitionScopes,
            key = "book-group-$group",
        ),
    )
}
