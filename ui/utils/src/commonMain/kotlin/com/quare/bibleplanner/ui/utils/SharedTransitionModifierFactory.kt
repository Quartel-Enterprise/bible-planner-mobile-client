package com.quare.bibleplanner.ui.utils

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.quare.bibleplanner.core.presentation.transition.SharedElementKeys
import com.quare.bibleplanner.ui.utils.transition.sharedElementWithRelayout

object SharedTransitionModifierFactory {
    @Composable
    fun getBookNameSharedTransitionModifier(
        sharedTransitionScope: SharedTransitionScope,
        animatedVisibilityScope: AnimatedVisibilityScope,
        bookName: String,
    ): Modifier = with(sharedTransitionScope) {
        Modifier.sharedElement(
            rememberSharedContentState(key = SharedElementKeys.buildBookNameKey(bookName)),
            animatedVisibilityScope = animatedVisibilityScope,
        )
    }

    @Composable
    fun getTopBarBookNameSharedTransitionModifier(
        sharedTransitionScope: SharedTransitionScope,
        animatedVisibilityScope: AnimatedVisibilityScope,
        bookName: String,
    ): Modifier = Modifier.sharedElementWithRelayout(
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope,
        key = SharedElementKeys.buildBookNameKey(bookName),
    )

    @Composable
    fun getReadTopBarSharedTransitionBookChapterModifier(
        sharedTransitionScope: SharedTransitionScope,
        animatedVisibilityScope: AnimatedVisibilityScope,
        chapterNumber: Int,
        bookName: String,
    ): Modifier = with(sharedTransitionScope) {
        Modifier.sharedElement(
            rememberSharedContentState(
                key = SharedElementKeys.buildReadTopBarBookChapterKey(
                    bookName = bookName,
                    chapterNumber = chapterNumber,
                ),
            ),
            animatedVisibilityScope = animatedVisibilityScope,
        )
    }
}
