package com.quare.bibleplanner.core.navigation.slot

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.feature.dayreadingcomplete.presentation.DayReadingCompleteBanner
import com.quare.bibleplanner.feature.read.presentation.DayCompletionBannerSlot

// Why: public so the iOS reader's entry in :shared draws the same banner as the shared reader.
object RootDayCompletionBanner : DayCompletionBannerSlot {
    @Composable
    override fun Content(
        day: PlanDayLocationModel,
        onDismissRequest: () -> Unit,
        modifier: Modifier,
    ) {
        DayReadingCompleteBanner(
            day = day,
            onDismissRequest = onDismissRequest,
            modifier = modifier,
        )
    }
}
